package com.ucsal.ted.programas.infraestrutura.seguranca;

import com.ucsal.ted.programas.infraestrutura.integracao.ServicoIndisponivelException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ValidadorSessao {
    private static final Logger log = LoggerFactory.getLogger(ValidadorSessao.class);
    private static final Set<String> METODOS_SEGUROS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final RestClient client;
    private final String identidade;
    private final String token;
    private final String nomeCookie;

    public ValidadorSessao(@LoadBalanced RestClient.Builder builder,
                           @Value("${ted.servicos.identidade:http://identidade-service}") String identidade,
                           @Value("${ted.internal-token:}") String token,
                           @Value("${ted.session-cookie-name:JSESSIONID}") String nomeCookie) {
        this.client = builder.build();
        this.identidade = identidade;
        this.token = token == null ? "" : token;
        this.nomeCookie = nomeCookie;
        if (this.token.length() < 32) {
            log.warn("TED_INTERNAL_TOKEN ausente ou curto: a validação de sessões e as APIs internas vão falhar");
        }
    }

    public UsuarioAutenticado validar(String sessao, String metodo, String csrf, String requestId) {
        boolean escrita = !METODOS_SEGUROS.contains(metodo.toUpperCase(Locale.ROOT));
        if (escrita && (csrf == null || csrf.isBlank())) throw new CsrfInvalidoException();
        String uri = identidade + "/internal/sessoes/validar";
        RestClient.RequestHeadersSpec<?> spec = escrita
                ? client.post().uri(uri).header("X-CSRF-TOKEN", csrf)
                : client.get().uri(uri);
        spec.header(HttpHeaders.COOKIE, nomeCookie + "=" + sessao)
                .header("X-TED-Internal-Token", token);
        if (requestId != null && !requestId.isBlank()) spec.header("X-Request-ID", requestId);
        try {
            return spec.exchange((request, response) -> {
                int status = response.getStatusCode().value();
                if (status == 200) {
                    UsuarioIdentidade usuario = response.bodyTo(UsuarioIdentidade.class);
                    if (usuario == null || usuario.id() == null || !usuario.ativo()) throw new SessaoInvalidaException();
                    return new UsuarioAutenticado(usuario.id(), usuario.nomeCompleto(), usuario.email(),
                            usuario.perfis() == null ? Set.of() : Set.copyOf(usuario.perfis()));
                }
                if (status == 401) throw new SessaoInvalidaException();
                if (status == 403) throw new CsrfInvalidoException();
                throw new ServicoIndisponivelException("identidade-service respondeu " + status);
            });
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("identidade-service indisponível", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UsuarioIdentidade(Long id, String nomeCompleto, String email, boolean ativo, Set<String> perfis) {}

    static final class SessaoInvalidaException extends RuntimeException {
        SessaoInvalidaException() { super(null, null, false, false); }
    }

    static final class CsrfInvalidoException extends RuntimeException {
        CsrfInvalidoException() { super(null, null, false, false); }
    }
}
