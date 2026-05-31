package com.quick_park_assist.serviceImpl;

import com.quick_park_assist.service.IRecommendationService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class RecommendationServiceImpl implements IRecommendationService {

    private static final Logger log = LogManager.getLogger(RecommendationServiceImpl.class);

    // Reads from application.properties — defaults to localhost:5000
    @Value("${ai.service.url:http://localhost:5000}")
    private String aiServiceUrl;

    private final RestTemplate restTemplate;

    public RecommendationServiceImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getRecommendations(Long userId, String location) {
        try {
            String url = aiServiceUrl + "/recommend";

            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("userId", userId);
            requestBody.put("location", location != null ? location : "");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.info("[AI] Calling recommendation service for userId={} location='{}'", userId, location);

            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                List<Map<String, Object>> spots = (List<Map<String, Object>>) body.get("recommendedSpots");
                boolean fallback = Boolean.TRUE.equals(body.get("fallback"));
                log.info("[AI] Got {} recommendations (fallback={})", spots != null ? spots.size() : 0, fallback);
                return spots != null ? spots : Collections.emptyList();
            }

        } catch (ResourceAccessException e) {
            // AI service is down — degrade gracefully, never crash the main app
            log.warn("[AI] Recommendation service unavailable: {}", e.getMessage());
        } catch (Exception e) {
            log.error("[AI] Unexpected error calling recommendation service", e);
        }

        return Collections.emptyList();
    }
}
