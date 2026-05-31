package com.quick_park_assist.service;

import com.quick_park_assist.entity.ParkingSpot;

import java.util.List;
import java.util.Map;

public interface IRecommendationService {
    /**
     * Returns AI-recommended parking spots for the given user.
     * Calls the Python Flask microservice at localhost:5000/recommend.
     *
     * @param userId   logged-in user's ID
     * @param location optional location hint (can be empty string)
     * @return list of spot maps containing spot details + reason label
     */
    List<Map<String, Object>> getRecommendations(Long userId, String location);
}
