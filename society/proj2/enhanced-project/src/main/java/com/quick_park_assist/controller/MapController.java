package com.quick_park_assist.controller;

import com.quick_park_assist.entity.ParkingSpot;
import com.quick_park_assist.repository.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/map")
public class MapController {

    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    @Value("${google.maps.api.key:YOUR_GOOGLE_MAPS_API_KEY_HERE}")
    private String googleMapsApiKey;

    @GetMapping
    public String showMap(Model model) {
        List<ParkingSpot> spots = parkingSpotRepository.findAll();
        model.addAttribute("spots", spots);
        model.addAttribute("apiKey", googleMapsApiKey);
        return "map";
    }

    @GetMapping("/spots")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getAllSpotsJson() {
        List<ParkingSpot> spots = parkingSpotRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (ParkingSpot spot : spots) {
            Map<String, Object> spotMap = new HashMap<>();
            spotMap.put("id", spot.getId());
            spotMap.put("location", spot.getLocation());
            spotMap.put("spotLocation", spot.getSpotLocation());
            spotMap.put("availability", spot.getAvailability());
            spotMap.put("pricePerHour", spot.getPricePerHour());
            spotMap.put("spotType", spot.getSpotType());
            spotMap.put("additionalInstructions", spot.getAdditionalInstructions());
            result.add(spotMap);
        }
        return ResponseEntity.ok(result);
    }
}
