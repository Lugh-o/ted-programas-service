package com.ucsal.ted.programas.infraestrutura.integracao;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ClientesConfig {

    @Bean(defaultCandidate = false)
    @LoadBalanced
    RestClient.Builder tedRestClientBuilder(@Value("${ted.http.connect-timeout:2s}") Duration conexao,
                                         @Value("${ted.http.read-timeout:5s}") Duration leitura) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(conexao).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(leitura);
        return RestClient.builder().requestFactory(fabrica);
    }
}
