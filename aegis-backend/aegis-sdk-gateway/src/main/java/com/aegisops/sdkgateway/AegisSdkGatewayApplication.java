package com.aegisops.sdkgateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class AegisSdkGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(AegisSdkGatewayApplication.class, args);
    }
}