package com.aegisops.incident.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class DecisionServiceClientConfig {

    @Bean
    public RestClient decisionServiceRestClient(
        @Value("${decisionService.baseUrl}") String decisionServiceBaseUrl
    ) {
        return RestClient.builder()
            .baseUrl(decisionServiceBaseUrl)
            .build();
    }
}