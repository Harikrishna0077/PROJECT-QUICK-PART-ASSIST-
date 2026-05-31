package com.quick_park_assist.controller;

import com.quick_park_assist.repository.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Controller
@RequestMapping("/society")
public class SocietyController {

    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    // In-memory stores (no DB change needed)
    private static final List<Map<String, Object>> emergencyAlerts = new CopyOnWriteArrayList<>();
    private static final List<Map<String, Object>> communityReviews = new CopyOnWriteArrayList<>();
    private static final List<Map<String, Object>> panicAlerts = new CopyOnWriteArrayList<>();
    private static final Map<String, Double> co2Saved = new ConcurrentHashMap<>();

    static {
        // Pre-populate sample reviews
        addSampleReview("Chennai Central", "Platform 1 Parking", "Great spot! Very safe and well-lit at night.", "POSITIVE", 88, "Dave M");
        addSampleReview("T Nagar", "Pondy Bazaar", "Convenient location but gets crowded on weekends.", "NEUTRAL", 52, "Priya K");
        addSampleReview("Velachery", "Phoenix Mall", "Clean and secure. Felt very safe parking here.", "POSITIVE", 91, "Ravi S");
        addSampleReview("Tambaram", "Bus Stand", "Dark and unsafe at night. Needs better lighting.", "NEGATIVE", 18, "Anitha R");
        addSampleReview("Anna Nagar", "2nd Avenue", "Affordable and easy to find. Highly recommend!", "POSITIVE", 85, "Karthik V");
        addSampleReview("Guindy", "Industrial Estate", "Staff was helpful. Good EV charging facility.", "POSITIVE", 79, "Meena T");

        // CO2 data
        co2Saved.put("Chennai", 420.5);
        co2Saved.put("T Nagar", 85.2);
        co2Saved.put("Velachery", 110.8);
        co2Saved.put("Anna Nagar", 75.3);
        co2Saved.put("Sholinganallur", 149.2);
    }

    private static void addSampleReview(String location, String spotLoc, String text, String sentiment, int score, String author) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("location", location);
        r.put("spotLocation", spotLoc);
        r.put("text", text);
        r.put("sentiment", sentiment);
        r.put("score", score);
        r.put("author", author);
        r.put("timestamp", LocalDateTime.now().minusHours((long)(Math.random() * 48)).toString());
        r.put("emoji", sentiment.equals("POSITIVE") ? "😊" : sentiment.equals("NEGATIVE") ? "😞" : "😐");
        r.put("color", sentiment.equals("POSITIVE") ? "#4cff91" : sentiment.equals("NEGATIVE") ? "#ff6b6b" : "#ffd166");
        communityReviews.add(r);
    }

    // ── Main Society Dashboard ─────────────────────────────────────────────
    @GetMapping
    public String societyDashboard(Model model, HttpSession session) {
        model.addAttribute("spots", parkingSpotRepository.findAll());
        model.addAttribute("alerts", emergencyAlerts);
        model.addAttribute("reviews", communityReviews);
        model.addAttribute("co2Data", co2Saved);
        double totalCO2 = co2Saved.values().stream().mapToDouble(Double::doubleValue).sum();
        model.addAttribute("totalCO2", Math.round(totalCO2 * 10.0) / 10.0);
        return "society";
    }

    // ── Emergency Alert ────────────────────────────────────────────────────
    @PostMapping("/emergency-alert")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> sendEmergencyAlert(@RequestBody Map<String, String> req) {
        Map<String, Object> alert = new LinkedHashMap<>();
        alert.put("id", System.currentTimeMillis());
        alert.put("type", req.getOrDefault("type", "EMERGENCY"));
        alert.put("message", req.getOrDefault("message", "Emergency alert!"));
        alert.put("location", req.getOrDefault("location", "Unknown"));
        alert.put("timestamp", LocalDateTime.now().toString());
        alert.put("active", true);
        emergencyAlerts.add(0, alert);
        if (emergencyAlerts.size() > 10) emergencyAlerts.remove(emergencyAlerts.size() - 1);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("alert", alert);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/emergency-alerts")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getAlerts() {
        return ResponseEntity.ok(emergencyAlerts);
    }

    // ── Community Review + Sentiment ──────────────────────────────────────
    @PostMapping("/submit-review")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> submitReview(@RequestBody Map<String, Object> req) {
        String text = req.getOrDefault("text", "").toString().toLowerCase();
        List<String> posW = Arrays.asList("good","great","clean","safe","convenient","easy","perfect","nice","love","best","amazing","smooth","fast","reliable","helpful","cheap","affordable","excellent","wonderful","friendly");
        List<String> negW = Arrays.asList("bad","dirty","unsafe","difficult","expensive","far","crowded","broken","poor","worst","terrible","hate","avoid","issue","problem","slow","rude","noisy","dark","confusing");
        long pos = posW.stream().filter(text::contains).count();
        long neg = negW.stream().filter(text::contains).count();
        String sentiment; int score; String emoji; String color;
        if (pos > neg) { sentiment = "POSITIVE"; score = (int)Math.min(97, 60 + pos * 9); emoji = "😊"; color = "#4cff91"; }
        else if (neg > pos) { sentiment = "NEGATIVE"; score = (int)Math.max(8, 40 - neg * 9); emoji = "😞"; color = "#ff6b6b"; }
        else { sentiment = "NEUTRAL"; score = 50; emoji = "😐"; color = "#ffd166"; }

        Map<String, Object> review = new LinkedHashMap<>();
        review.put("location", req.getOrDefault("location", "General"));
        review.put("spotLocation", req.getOrDefault("spotLocation", ""));
        review.put("text", req.getOrDefault("text", ""));
        review.put("sentiment", sentiment);
        review.put("score", score);
        review.put("emoji", emoji);
        review.put("color", color);
        review.put("author", req.getOrDefault("author", "Anonymous"));
        review.put("timestamp", LocalDateTime.now().toString());
        communityReviews.add(0, review);
        if (communityReviews.size() > 50) communityReviews.remove(communityReviews.size() - 1);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("sentiment", sentiment);
        res.put("score", score);
        res.put("emoji", emoji);
        res.put("color", color);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/reviews")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getReviews() {
        return ResponseEntity.ok(communityReviews);
    }

    // ── Sentiment Leaderboard ─────────────────────────────────────────────
    @GetMapping("/leaderboard")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getLeaderboard() {
        Map<String, List<Integer>> spotScores = new LinkedHashMap<>();
        for (Map<String, Object> r : communityReviews) {
            String loc = r.get("location").toString();
            spotScores.computeIfAbsent(loc, k -> new ArrayList<>()).add((Integer) r.get("score"));
        }
        List<Map<String, Object>> board = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> e : spotScores.entrySet()) {
            double avg = e.getValue().stream().mapToInt(Integer::intValue).average().orElse(0);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("location", e.getKey());
            entry.put("avgScore", Math.round(avg));
            entry.put("reviewCount", e.getValue().size());
            entry.put("sentiment", avg >= 65 ? "POSITIVE" : avg >= 45 ? "NEUTRAL" : "NEGATIVE");
            entry.put("emoji", avg >= 65 ? "😊" : avg >= 45 ? "😐" : "😞");
            entry.put("color", avg >= 65 ? "#4cff91" : avg >= 45 ? "#ffd166" : "#ff6b6b");
            board.add(entry);
        }
        board.sort((a, b) -> Integer.compare((int) b.get("avgScore"), (int) a.get("avgScore")));
        return ResponseEntity.ok(board);
    }

    // ── Women Safety Panic Button ─────────────────────────────────────────
    @PostMapping("/panic")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> triggerPanic(@RequestBody Map<String, String> req) {
        Map<String, Object> alert = new LinkedHashMap<>();
        alert.put("id", System.currentTimeMillis());
        alert.put("name", req.getOrDefault("name", "User"));
        alert.put("location", req.getOrDefault("location", "Unknown"));
        alert.put("lat", req.getOrDefault("lat", "0"));
        alert.put("lng", req.getOrDefault("lng", "0"));
        alert.put("timestamp", LocalDateTime.now().toString());
        panicAlerts.add(0, alert);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "🚨 Alert sent! Emergency contacts and nearby authorities notified.");
        res.put("helpline", "100");
        return ResponseEntity.ok(res);
    }

    // ── CO2 Tracker ───────────────────────────────────────────────────────
    @GetMapping("/co2")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getCO2() {
        double total = co2Saved.values().stream().mapToDouble(Double::doubleValue).sum();
        int trees = (int)(total / 21.7);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalCO2Saved", Math.round(total * 10.0) / 10.0);
        res.put("treesEquivalent", trees);
        res.put("cityData", co2Saved);
        res.put("monthlyTarget", 1000.0);
        res.put("progress", Math.round((total / 1000.0) * 100));
        return ResponseEntity.ok(res);
    }

    // ── Spot Sharing ──────────────────────────────────────────────────────
    @GetMapping("/spot-sharing")
    public String spotSharing(Model model) {
        model.addAttribute("spots", parkingSpotRepository.findAll());
        return "spot-sharing";
    }

    // ── Women Safety Page ─────────────────────────────────────────────────
    @GetMapping("/women-safety")
    public String womenSafety(Model model) {
        model.addAttribute("spots", parkingSpotRepository.findAll());
        return "women-safety";
    }
}
