package com.ucsal.ted.programas.infraestrutura.auditoria;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra tentativas de escrita recusadas sem depender da transação que falhou. */
@Component
public class AuditoriaFalhasInterceptor implements HandlerInterceptor, WebMvcConfigurer {
    private static final Logger log = LoggerFactory.getLogger(AuditoriaFalhasInterceptor.class);
    private final AuditoriaOutbox auditoria;

    public AuditoriaFalhasInterceptor(AuditoriaOutbox auditoria) {
        this.auditoria = auditoria;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, Exception erro) {
        int status = response.getStatus();
        if (erro != null && status < 400) status = 500;
        if (status < 400) return;
        String metodo = request.getMethod();
        String tipo = switch (metodo) {
            case "POST" -> "CADASTRO";
            case "PUT", "PATCH" -> "ALTERACAO";
            case "DELETE" -> "REMOCAO";
            default -> null;
        };
        if (tipo == null) return;
        if ("/api/seguranca/senha".equals(request.getRequestURI())) tipo = "ALTERACAO";
        Object padrao = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String rota = padrao == null ? request.getRequestURI() : padrao.toString();
        Object variaveis = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        Object id = variaveis instanceof Map<?, ?> mapa ? mapa.get("id") : null;
        try {
            auditoria.registrarFalha(tipo, metodo, rota, id, status);
        } catch (RuntimeException falha) {
            log.error("Falha ao persistir evento de auditoria da rota {}", rota, falha);
        }
    }
}
