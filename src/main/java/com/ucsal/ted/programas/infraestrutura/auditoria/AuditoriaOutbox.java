package com.ucsal.ted.programas.infraestrutura.auditoria;

import com.ucsal.ted.programas.infraestrutura.seguranca.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Grava o evento na transação local e o entrega depois, sem acessar o banco da Auditoria. */
@Component
public class AuditoriaOutbox {
    private static final Logger log = LoggerFactory.getLogger(AuditoriaOutbox.class);
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final RestClient client;
    private final String destino;
    private final String token;
    private final String origem;

    public AuditoriaOutbox(JdbcTemplate db, PlatformTransactionManager manager,
                           @LoadBalanced RestClient.Builder builder,
                           @Value("${ted.auditoria.url:http://auditoria-service}") String destino,
                           @Value("${ted.internal-token:}") String token,
                           @Value("${spring.application.name}") String origem) {
        this.db = db;
        this.tx = new TransactionTemplate(manager);
        this.client = builder.build();
        this.destino = destino;
        this.token = token;
        this.origem = origem;
    }

    /** Chamar dentro da transação que altera o agregado, depois de obter seu ID. */
    public void registrar(String tipo, String metodo, String rota, Object recursoId, int statusHttp) {
        HttpServletRequest request = requisicao();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (request == null || !request.getRequestURI().startsWith("/api/") || auth == null) return;
        if (!(auth.getPrincipal() instanceof UsuarioAutenticado usuario)) return;
        Long usuarioId = usuario.id();
        String usuarioNome = usuario.nomeCompleto();
        String usuarioEmail = usuario.email();
        String recebido = request.getHeader("X-Request-ID");
        String correlacaoId = recebido != null && recebido.matches("[A-Za-z0-9._-]{1,64}") ? recebido : null;
        db.update("""
                INSERT INTO auditoria_pendente(id, ocorrido_em, usuario_id, usuario_email, usuario_nome,
                    tipo, metodo, rota, recurso_id, status_http, correlacao_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), Timestamp.from(Instant.now()), usuarioId, usuarioEmail,
                usuarioNome, tipo, metodo, rota, recursoId == null ? null : recursoId.toString(),
                statusHttp, correlacaoId);
    }

    /** Falhas são gravadas depois do rollback da operação de negócio. */
    public void registrarFalha(String tipo, String metodo, String rota, Object recursoId, int statusHttp) {
        tx.executeWithoutResult(ignored -> registrar(tipo, metodo, rota, recursoId, statusHttp));
    }

    @Scheduled(initialDelayString = "${ted.auditoria.intervalo-ms:5000}",
               fixedDelayString = "${ted.auditoria.intervalo-ms:5000}")
    public void entregar() {
        tx.executeWithoutResult(ignored -> {
            List<Evento> eventos = db.query("""
                    SELECT id, ocorrido_em, usuario_id, usuario_email, usuario_nome, tipo,
                           metodo, rota, recurso_id, status_http, correlacao_id
                    FROM auditoria_pendente
                    WHERE entregue_em IS NULL AND proxima_tentativa <= CURRENT_TIMESTAMP
                    ORDER BY ocorrido_em LIMIT 100 FOR UPDATE SKIP LOCKED
                    """, (rs, row) -> new Evento(rs.getObject("id", UUID.class), origem,
                    rs.getTimestamp("ocorrido_em").toInstant(), (Long) rs.getObject("usuario_id"),
                    rs.getString("usuario_email"), rs.getString("usuario_nome"), rs.getString("tipo"),
                    rs.getString("metodo"), rs.getString("rota"), rs.getString("recurso_id"),
                    rs.getInt("status_http"), rs.getString("correlacao_id")));
            if (eventos.isEmpty()) return;
            try {
                client.post().uri(destino + "/internal/auditoria/lote")
                        .header("X-TED-Internal-Token", token)
                        .body(eventos).retrieve().toBodilessEntity();
                for (Evento evento : eventos) {
                    db.update("UPDATE auditoria_pendente SET entregue_em=CURRENT_TIMESTAMP, tentativas=tentativas+1 WHERE id=?",
                            evento.id());
                }
            } catch (RuntimeException erro) {
                for (Evento evento : eventos) {
                    db.update("""
                            UPDATE auditoria_pendente
                            SET tentativas=tentativas+1,
                                proxima_tentativa=CURRENT_TIMESTAMP +
                                    (LEAST(3600, POWER(2, LEAST(tentativas+1, 12))) * INTERVAL '1 second')
                            WHERE id=?
                            """, evento.id());
                }
                log.warn("Entrega de {} eventos de auditoria pendente: {}", eventos.size(), erro.toString());
            }
        });
    }

    private static HttpServletRequest requisicao() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                ? atributos.getRequest() : null;
    }

    private record Evento(UUID id, String origem, Instant ocorridoEm, Long usuarioId,
                          String usuarioEmail, String usuarioNome, String tipo, String metodo,
                          String rota, String recursoId, int statusHttp, String correlacaoId) {}
}
