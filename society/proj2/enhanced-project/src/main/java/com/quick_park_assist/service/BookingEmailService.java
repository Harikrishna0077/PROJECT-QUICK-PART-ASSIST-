package com.quick_park_assist.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class BookingEmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendBookingConfirmation(
            String toEmail,
            String userName,
            String bookingId,
            String spotLocation,
            String location,
            String spotType,
            Double pricePerHour,
            Double duration,
            Double totalPrice,
            Date startTime,
            Date endTime,
            String mobileNumber,
            String qrCodeBase64
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("✅ Booking Confirmed! #" + bookingId + " — Smart Parking");

            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a");
            String startStr = startTime != null ? sdf.format(startTime) : "N/A";
            String endStr = endTime != null ? sdf.format(endTime) : "N/A";

            String html = buildEmailHtml(
                userName, bookingId, spotLocation, location, spotType,
                pricePerHour, duration, totalPrice, startStr, endStr,
                mobileNumber, qrCodeBase64
            );

            helper.setText(html, true);
            mailSender.send(message);
            System.out.println("[EMAIL] Booking confirmation sent to: " + toEmail);
        } catch (Exception e) {
            System.err.println("[EMAIL] Failed to send booking confirmation: " + e.getMessage());
        }
    }

    private String buildEmailHtml(
            String userName, String bookingId, String spotLocation,
            String location, String spotType, Double pricePerHour,
            Double duration, Double totalPrice, String startTime,
            String endTime, String mobileNumber, String qrCodeBase64
    ) {
        String qrSection = "";
        if (qrCodeBase64 != null && !qrCodeBase64.isEmpty()) {
            qrSection = "<div style='text-align:center;margin:24px 0;'>" +
                "<p style='color:#666;font-size:13px;margin-bottom:12px;'>Scan this QR code at parking entry and exit</p>" +
                "<img src='data:image/png;base64," + qrCodeBase64 + "' width='180' height='180' style='border-radius:12px;padding:8px;background:#fff;border:2px solid #e0e0e0;'/>" +
                "</div>";
        }

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#f0f4ff;font-family:Segoe UI,Arial,sans-serif;'>" +
            "<div style='max-width:600px;margin:30px auto;background:#fff;border-radius:20px;overflow:hidden;box-shadow:0 8px 30px rgba(0,0,0,0.12);'>" +

            // HEADER
            "<div style='background:linear-gradient(135deg,#1a2a6c,#5f89ff,#9d7bfe);padding:36px 30px;text-align:center;'>" +
            "<div style='font-size:42px;margin-bottom:8px;'>🅿️</div>" +
            "<h1 style='color:#fff;margin:0;font-size:26px;font-weight:800;'>Booking Confirmed!</h1>" +
            "<p style='color:rgba(255,255,255,0.8);margin:8px 0 0;font-size:14px;'>Smart Parking Booking — Your spot is reserved!</p>" +
            "</div>" +

            // GREETING
            "<div style='padding:28px 30px 0;'>" +
            "<p style='color:#333;font-size:16px;margin:0;'>Hi <b>" + userName + "</b> 👋</p>" +
            "<p style='color:#666;font-size:14px;margin:8px 0 0;'>Your parking spot has been successfully booked. Here are your booking details:</p>" +
            "</div>" +

            // BOOKING ID BADGE
            "<div style='margin:20px 30px;background:linear-gradient(135deg,#f0f4ff,#e8ecff);border-radius:12px;padding:16px;text-align:center;border:2px solid #c5d0ff;'>" +
            "<div style='color:#5f89ff;font-size:12px;font-weight:700;letter-spacing:2px;'>BOOKING ID</div>" +
            "<div style='color:#1a2a6c;font-size:28px;font-weight:900;margin:4px 0;'>#" + bookingId + "</div>" +
            "<div style='background:#4cff91;color:#003300;border-radius:20px;display:inline-block;padding:4px 16px;font-size:12px;font-weight:700;'>✅ CONFIRMED</div>" +
            "</div>" +

            // DETAILS TABLE
            "<div style='margin:0 30px;'>" +
            "<table style='width:100%;border-collapse:collapse;'>" +
            buildRow("📍", "Location", location) +
            buildRow("🅿️", "Spot", spotLocation) +
            buildRow("🚗", "Spot Type", spotType) +
            buildRow("📅", "Start Time", startTime) +
            buildRow("🏁", "End Time", endTime) +
            buildRow("⏱️", "Duration", duration + " hours") +
            buildRow("💰", "Price per Hour", "Rs." + String.format("%.0f", pricePerHour)) +
            buildRow("📱", "Mobile", mobileNumber) +
            "</table>" +
            "</div>" +

            // TOTAL PRICE
            "<div style='margin:20px 30px;background:linear-gradient(135deg,#1a2a6c,#5f89ff);border-radius:12px;padding:20px;text-align:center;'>" +
            "<div style='color:rgba(255,255,255,0.7);font-size:13px;'>Total Amount</div>" +
            "<div style='color:#fff;font-size:36px;font-weight:900;margin:4px 0;'>Rs." + String.format("%.2f", totalPrice) + "</div>" +
            "<div style='color:rgba(255,255,255,0.6);font-size:12px;'>Pay at exit or via Razorpay</div>" +
            "</div>" +

            // QR CODE
            qrSection +

            // FEATURES
            "<div style='margin:0 30px 20px;background:#f9f9f9;border-radius:12px;padding:18px;'>" +
            "<p style='color:#333;font-size:14px;font-weight:700;margin:0 0 12px;'>📋 What to do next:</p>" +
            "<div style='display:flex;flex-direction:column;gap:8px;'>" +
            buildStep("1", "Show this email or QR code at the parking entry gate") +
            buildStep("2", "Park your vehicle in the reserved spot") +
            buildStep("3", "Scan QR code at exit to complete your session") +
            buildStep("4", "Pay via Razorpay or cash at the exit") +
            "</div></div>" +

            // AI FEATURES PROMO
            "<div style='margin:0 30px 20px;background:linear-gradient(135deg,#fff0ff,#f0f4ff);border-radius:12px;padding:18px;border:1px solid #e0d0ff;'>" +
            "<p style='color:#5f89ff;font-size:13px;font-weight:700;margin:0 0 10px;'>🤖 AI Features Available in Your App:</p>" +
            "<div style='display:grid;grid-template-columns:1fr 1fr;gap:8px;font-size:12px;color:#666;'>" +
            "<div>🗺️ Live Map with Directions</div><div>💰 Smart Price Prediction</div>" +
            "<div>📊 Demand Forecasting</div><div>😊 Sentiment Analysis</div>" +
            "<div>🚨 Emergency Alerts</div><div>💜 Women Safety Zone</div>" +
            "</div></div>" +

            // FOOTER
            "<div style='background:#1a2a6c;padding:24px 30px;text-align:center;'>" +
            "<p style='color:rgba(255,255,255,0.9);font-size:14px;font-weight:700;margin:0;'>Smart Parking Booking</p>" +
            "<p style='color:rgba(255,255,255,0.5);font-size:12px;margin:6px 0 0;'>Making Chennai smarter, one parking spot at a time 🏙️</p>" +
            "<p style='color:rgba(255,255,255,0.4);font-size:11px;margin:10px 0 0;'>Need help? Contact us at support@smartparking.in</p>" +
            "</div>" +

            "</div></body></html>";
    }

    private String buildRow(String icon, String label, String value) {
        return "<tr style='border-bottom:1px solid #f0f0f0;'>" +
            "<td style='padding:12px 8px;font-size:18px;width:36px;'>" + icon + "</td>" +
            "<td style='padding:12px 8px;color:#888;font-size:13px;width:140px;'>" + label + "</td>" +
            "<td style='padding:12px 8px;color:#222;font-size:14px;font-weight:600;'>" + value + "</td>" +
            "</tr>";
    }

    private String buildStep(String num, String text) {
        return "<div style='display:flex;align-items:flex-start;gap:10px;margin-bottom:8px;'>" +
            "<div style='background:#5f89ff;color:#fff;border-radius:50%;width:22px;height:22px;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:800;flex-shrink:0;'>" + num + "</div>" +
            "<div style='color:#555;font-size:13px;'>" + text + "</div>" +
            "</div>";
    }
}
