package com.quick_park_assist.controller;

import com.quick_park_assist.service.IRecommendationService;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * REST controller that exposes AI parking recommendations to the frontend.
 * Called by myBookingSpot.html via fetch('/api/recommendations?location=...')
 */
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private static final Logger log = LogManager.getLogger(RecommendationController.class);

    @Autowired
    private IRecommendationService recommendationService;

    /**
     * GET /api/recommendations?location=Chennai
     *
     * Returns up to 3 AI-recommended parking spots as JSON.
     * Requires active session (userId must be set).
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getRecommendations(
            @RequestParam(value = "location", required = false, defaultValue = "") String location,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            log.warn("[AI] Recommendation request without active session");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.emptyList());
        }

        log.info("[AI] Recommendation request — userId={}, location='{}'", userId, location);
        List<Map<String, Object>> spots = recommendationService.getRecommendations(userId, location);
        return ResponseEntity.ok(spots);
    }
}
