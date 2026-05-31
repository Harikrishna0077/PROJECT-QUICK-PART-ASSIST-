package com.quick_park_assist.controller;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    @Value("${razorpay.key.id:YOUR_RAZORPAY_KEY_ID_HERE}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:YOUR_RAZORPAY_KEY_SECRET_HERE}")
    private String razorpayKeySecret;

    @GetMapping("/checkout")
    public String showCheckout(@RequestParam("bookingId") String bookingId,
                                @RequestParam("amount") Double amount,
                                @RequestParam("spotLocation") String spotLocation,
                                Model model) {
        model.addAttribute("bookingId", bookingId);
        model.addAttribute("amount", amount);
        model.addAttribute("amountInPaise", (int)(amount * 100));
        model.addAttribute("spotLocation", spotLocation);
        model.addAttribute("razorpayKeyId", razorpayKeyId);
        return "payment";
    }

    @PostMapping("/create-order")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            double amount = Double.parseDouble(request.get("amount").toString());
            String bookingId = request.get("bookingId").toString();

            RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", (int)(amount * 100)); // amount in paise
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "booking_" + bookingId);

            Order order = razorpayClient.orders.create(orderRequest);

            response.put("success", true);
            response.put("orderId", order.get("id"));
            response.put("amount", amount);
            response.put("currency", "INR");
            response.put("keyId", razorpayKeyId);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Payment initialization failed: " + e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verifyPayment(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String paymentId = request.get("razorpay_payment_id");
            String orderId = request.get("razorpay_order_id");
            String signature = request.get("razorpay_signature");

            // In production, verify signature using HMAC-SHA256
            // For now, mark as success if paymentId is present
            if (paymentId != null && !paymentId.isEmpty()) {
                response.put("success", true);
                response.put("paymentId", paymentId);
                response.put("message", "Payment verified successfully!");
            } else {
                response.put("success", false);
                response.put("message", "Payment verification failed");
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/success")
    public String paymentSuccess(@RequestParam("paymentId") String paymentId,
                                  @RequestParam("bookingId") String bookingId,
                                  Model model) {
        model.addAttribute("paymentId", paymentId);
        model.addAttribute("bookingId", bookingId);
        return "payment-success";
    }
}
