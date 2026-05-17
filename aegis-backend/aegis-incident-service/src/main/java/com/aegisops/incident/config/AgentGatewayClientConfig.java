package com.aegisops.incident.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AgentGatewayClientConfig {

    @Bean
    public RestClient agentGatewayRestClient(
        @Value("${agentGateway.baseUrl}") String agentGatewayBaseUrl
    ) {
        return RestClient.builder()
            .baseUrl(agentGatewayBaseUrl)
            .build();
    }
}
