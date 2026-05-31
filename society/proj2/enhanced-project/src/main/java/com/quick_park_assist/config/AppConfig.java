package com.quick_park_assist.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {

    /**
     * RestTemplate bean used by RecommendationServiceImpl
     * to call the Python AI microservice.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
