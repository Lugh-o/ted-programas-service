package com.ucsal.ted.programas.infraestrutura.integracao;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Chamadas às APIs internas de outros serviços, com credencial técnica e propagação do X-Request-ID.
 * 404 vira Optional vazio; erros, timeouts e ausência de instâncias viram ServicoIndisponivelException.
 */
@Component
public class ClienteInterno {
    private final RestClient client;
    private final String token;

    public ClienteInterno(@LoadBalanced RestClient.Builder builder, @Value("${ted.internal-token:}") String token) {
        this.client = builder.build();
        this.token = token == null ? "" : token;
    }

    public <T> Optional<T> buscar(String uri, Class<T> tipo, Object... variaveis) {
        return trocar(client.get().uri(uri, variaveis), ParameterizedTypeReference.forType(tipo));
    }

    public <T> List<T> listar(String uri, ParameterizedTypeReference<List<T>> tipo, Object... variaveis) {
        return trocar(client.get().uri(uri, variaveis), tipo).orElse(List.of());
    }

    /** Escrita idempotente (PUT/DELETE). 404 vira Optional vazio; 409 vira ConflitoInternoException. */
    public <T> Optional<T> escrever(HttpMethod metodo, String uri, Object corpo, Class<T> tipo, Object... variaveis) {
        RestClient.RequestBodySpec spec = client.method(metodo).uri(uri, variaveis);
        if (corpo != null) spec.body(corpo);
        return trocar(spec, ParameterizedTypeReference.forType(tipo));
    }

    private <R> Optional<R> trocar(RestClient.RequestHeadersSpec<?> spec, ParameterizedTypeReference<R> tipo) {
        spec.header("X-TED-Internal-Token", token);
        String requestId = requestIdAtual();
        if (requestId != null) spec.header("X-Request-ID", requestId);
        try {
            return spec.exchange((request, response) -> {
                int status = response.getStatusCode().value();
                if (status == 404) return Optional.<R>empty();
                if (status == 409) throw new ConflitoInternoException(lerDetalhe(response.bodyTo(String.class)));
                if (status < 200 || status > 299) {
                    throw new ServicoIndisponivelException(request.getURI().getHost() + " respondeu " + status);
                }
                if (tipo.getType() == Void.class) return Optional.<R>empty();
                return Optional.ofNullable(response.bodyTo(tipo));
            });
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("Serviço interno indisponível", e);
        }
    }

    private static String lerDetalhe(String corpo) {
        if (corpo == null || corpo.isBlank()) return "Conflito informado por outro serviço";
        int inicio = corpo.indexOf("\"detail\"");
        if (inicio < 0) return "Conflito informado por outro serviço";
        int aspas = corpo.indexOf('"', corpo.indexOf(':', inicio) + 1);
        int fim = corpo.indexOf('"', aspas + 1);
        return aspas > 0 && fim > aspas ? corpo.substring(aspas + 1, fim) : "Conflito informado por outro serviço";
    }

    private static String requestIdAtual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpServletRequest request = atributos.getRequest();
            return request.getHeader("X-Request-ID");
        }
        return null;
    }

    /** O outro serviço recusou a operação por regra de negócio (HTTP 409). */
    public static class ConflitoInternoException extends RuntimeException {
        public ConflitoInternoException(String mensagem) {
            super(mensagem);
        }
    }
}
