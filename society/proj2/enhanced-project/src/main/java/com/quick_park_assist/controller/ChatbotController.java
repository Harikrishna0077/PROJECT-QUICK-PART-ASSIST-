package com.quick_park_assist.controller;

import com.quick_park_assist.entity.ParkingSpot;
import com.quick_park_assist.repository.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/chatbot")
public class ChatbotController {

    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    @PostMapping("/message")
    public ResponseEntity<Map<String, String>> processMessage(@RequestBody Map<String, String> request) {
        String userMessage = request.getOrDefault("message", "").toLowerCase().trim();
        String response = generateResponse(userMessage);
        Map<String, String> result = new HashMap<>();
        result.put("reply", response);
        return ResponseEntity.ok(result);
    }

    private String generateResponse(String message) {
        List<ParkingSpot> allSpots = parkingSpotRepository.findAll();

        // Available spots query
        if (message.contains("available") || message.contains("free") || message.contains("empty")) {
            List<ParkingSpot> available = allSpots.stream()
                .filter(s -> "Available".equalsIgnoreCase(s.getAvailability()))
                .collect(Collectors.toList());

            if (available.isEmpty()) return "😔 Sorry, no spots are available right now. Please check back soon!";

            // Check if asking about specific location
            for (ParkingSpot spot : available) {
                if (message.contains(spot.getLocation().toLowerCase())) {
                    return String.format("✅ Available spot found!\n📍 Location: %s\n🅿️ Spot: %s\n💰 Price: ₹%.0f/hr\n🚗 Type: %s",
                        spot.getLocation(), spot.getSpotLocation(), spot.getPricePerHour(), spot.getSpotType());
                }
            }

            StringBuilder sb = new StringBuilder("✅ Available spots (" + available.size() + " found):\n");
            available.stream().limit(3).forEach(s ->
                sb.append(String.format("📍 %s - %s (₹%.0f/hr)\n", s.getLocation(), s.getSpotLocation(), s.getPricePerHour()))
            );
            return sb.toString();
        }

        // Unavailable spots query
        if (message.contains("unavailable") || message.contains("occupied") || message.contains("full") || message.contains("busy")) {
            List<ParkingSpot> occupied = allSpots.stream()
                .filter(s -> !"Available".equalsIgnoreCase(s.getAvailability()))
                .collect(Collectors.toList());

            if (occupied.isEmpty()) return "🎉 Great news! All spots are currently available!";

            StringBuilder sb = new StringBuilder("🔴 Occupied spots (" + occupied.size() + "):\n");
            occupied.stream().limit(3).forEach(s ->
                sb.append(String.format("📍 %s - %s\n", s.getLocation(), s.getSpotLocation()))
            );
            return sb.toString();
        }

        // Price query
        if (message.contains("price") || message.contains("cost") || message.contains("rate") || message.contains("cheap")) {
            List<ParkingSpot> sorted = allSpots.stream()
                .filter(s -> "Available".equalsIgnoreCase(s.getAvailability()))
                .sorted(Comparator.comparingDouble(ParkingSpot::getPricePerHour))
                .collect(Collectors.toList());

            if (sorted.isEmpty()) return "No available spots to show prices for.";

            StringBuilder sb = new StringBuilder("💰 Cheapest available spots:\n");
            sorted.stream().limit(3).forEach(s ->
                sb.append(String.format("📍 %s: ₹%.0f/hr\n", s.getLocation(), s.getPricePerHour()))
            );
            return sb.toString();
        }

        // EV query
        if (message.contains("ev") || message.contains("electric") || message.contains("charging")) {
            List<ParkingSpot> evSpots = allSpots.stream()
                .filter(s -> s.getSpotType() != null && s.getSpotType().toLowerCase().contains("ev"))
                .collect(Collectors.toList());

            if (evSpots.isEmpty()) return "⚡ No EV charging spots found. Check /ev-charging/add to add one!";

            StringBuilder sb = new StringBuilder("⚡ EV Charging spots:\n");
            evSpots.forEach(s ->
                sb.append(String.format("📍 %s - %s (%s) ₹%.0f/hr\n",
                    s.getLocation(), s.getSpotLocation(), s.getAvailability(), s.getPricePerHour()))
            );
            return sb.toString();
        }

        // Total count
        if (message.contains("how many") || message.contains("total") || message.contains("count")) {
            long available = allSpots.stream().filter(s -> "Available".equalsIgnoreCase(s.getAvailability())).count();
            long occupied = allSpots.size() - available;
            return String.format("📊 Parking Stats:\n✅ Available: %d spots\n🔴 Occupied: %d spots\n📍 Total: %d spots",
                available, occupied, allSpots.size());
        }

        // Location specific search
        for (ParkingSpot spot : allSpots) {
            if (spot.getLocation() != null && message.contains(spot.getLocation().toLowerCase())) {
                return String.format("📍 %s Parking:\n🅿️ Spot: %s\n🔵 Status: %s\n💰 Price: ₹%.0f/hr\n🚗 Type: %s\nℹ️ %s",
                    spot.getLocation(), spot.getSpotLocation(), spot.getAvailability(),
                    spot.getPricePerHour(), spot.getSpotType(), spot.getAdditionalInstructions());
            }
        }

        // Help
        if (message.contains("help") || message.contains("hi") || message.contains("hello") || message.contains("hey")) {
            return "👋 Hi! I'm your Smart Parking Assistant!\n\nYou can ask me:\n✅ 'Show available spots'\n🔴 'Show occupied spots'\n💰 'What are the cheapest spots?'\n⚡ 'Show EV charging spots'\n📊 'How many spots are available?'\n📍 'Spots in T Nagar'\n\nHow can I help you? 🚗";
        }

        return "🤔 I didn't understand that. Try asking:\n• 'Show available spots'\n• 'Spots in Chennai'\n• 'EV charging spots'\n• 'Cheapest parking'\n\nType 'help' for more options!";
    }
}
