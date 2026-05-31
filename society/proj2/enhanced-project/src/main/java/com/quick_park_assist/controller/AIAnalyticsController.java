package com.quick_park_assist.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/ai")
public class AIAnalyticsController {

    @Value("${ai.service.url:http://localhost:5000}")
    private String aiServiceUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    // ── Analytics Dashboard ──────────────────────────────────────────────────
    @GetMapping("/analytics")
    public String showAnalytics(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "redirect:/login";

        try {
            String url = aiServiceUrl + "/analytics/" + userId;
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            model.addAttribute("analytics", response.getBody());
        } catch (Exception e) {
            model.addAttribute("analytics", null);
            model.addAttribute("error", "AI Analytics service unavailable");
        }
        return "ai-analytics";
    }

    // ── Demand Forecast ──────────────────────────────────────────────────────
    @GetMapping("/forecast")
    @ResponseBody
    public ResponseEntity<Map> getDemandForecast() {
        try {
            String url = aiServiceUrl + "/demand-forecast";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Forecast unavailable: " + e.getMessage());
            return ResponseEntity.ok(err);
        }
    }

    // ── Price Prediction ─────────────────────────────────────────────────────
    @PostMapping("/predict-price")
    @ResponseBody
    public ResponseEntity<Map> predictPrice(@RequestBody Map<String, Object> request) {
        try {
            String url = aiServiceUrl + "/predict-price";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Price prediction unavailable");
            return ResponseEntity.ok(err);
        }
    }

    // ── Sentiment Analysis ───────────────────────────────────────────────────
    @PostMapping("/sentiment")
    @ResponseBody
    public ResponseEntity<Map> analyzeSentiment(@RequestBody Map<String, String> request) {
        try {
            String url = aiServiceUrl + "/sentiment";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Sentiment analysis unavailable");
            return ResponseEntity.ok(err);
        }
    }

    // ── Notifications ────────────────────────────────────────────────────────
    @GetMapping("/notifications")
    @ResponseBody
    public ResponseEntity<Map> getNotifications(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).build();
        try {
            String url = aiServiceUrl + "/notifications/" + userId;
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("notifications", java.util.Collections.emptyList());
            result.put("count", 0);
            return ResponseEntity.ok(result);
        }
    }
}
