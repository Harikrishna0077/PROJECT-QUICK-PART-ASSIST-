"""
Quick Park Assist - Enhanced AI Service v2.0
Features:
  1. KNN Collaborative Filtering Recommendations
  2. Smart Price Prediction
  3. Demand Forecasting
  4. Sentiment Analysis
  5. Parking Behaviour Analytics
  6. Smart Notifications
Run: python app.py  (starts on port 5000)
"""

from flask import Flask, request, jsonify
import pandas as pd
import numpy as np
from sklearn.neighbors import NearestNeighbors
import mysql.connector
import os
from datetime import datetime, timedelta

app = Flask(__name__)

DB_CONFIG = {
    "host": os.getenv("DB_HOST", "localhost"),
    "port": int(os.getenv("DB_PORT", 3306)),
    "database": os.getenv("DB_NAME", "quick_park_assist"),
    "user": os.getenv("DB_USER", "root"),
    "password": os.getenv("DB_PASS", "Hari@0077"),
}

def get_conn():
    return mysql.connector.connect(**DB_CONFIG)

def get_booking_dataframe():
    try:
        conn = get_conn()
        df = pd.read_sql("""
            SELECT b.user_id, b.spotid AS spot_id, COUNT(*) AS booking_count
            FROM booking_spot b GROUP BY b.user_id, b.spotid
        """, conn)
        conn.close()
        return df
    except Exception as e:
        print(f"[AI] DB error: {e}")
        return pd.DataFrame(columns=["user_id", "spot_id", "booking_count"])

def get_all_spots(location_query=None):
    try:
        conn = get_conn()
        if location_query:
            like = f"%{location_query}%"
            df = pd.read_sql("""
                SELECT id, location, spot_location, availability, price_per_hour, spot_type, additional_instructions
                FROM parking_spot WHERE availability = 'Available' AND spot_type != 'EV_SPOT'
                  AND (location LIKE %s OR spot_location LIKE %s)
            """, conn, params=(like, like))
        else:
            df = pd.read_sql("""
                SELECT id, location, spot_location, availability, price_per_hour, spot_type, additional_instructions
                FROM parking_spot WHERE availability = 'Available' AND spot_type != 'EV_SPOT'
            """, conn)
        conn.close()
        return df
    except Exception as e:
        print(f"[AI] DB error fetching spots: {e}")
        return pd.DataFrame()

def _format_spots(df, reason):
    spots = []
    for _, row in df.iterrows():
        spots.append({
            "id": int(row["id"]),
            "location": str(row.get("location", "")),
            "spotLocation": str(row.get("spot_location", "")),
            "pricePerHour": float(row.get("price_per_hour", 0)),
            "spotType": str(row.get("spot_type", "")),
            "availability": str(row.get("availability", "Available")),
            "additionalInstructions": str(row.get("additional_instructions", "")),
            "reason": reason,
        })
    return spots

# ── 1. Health ──────────────────────────────────────────────────────────────────
@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "service": "QuickParkAssist AI Service v2.0"})

# ── 2. KNN Recommendations ────────────────────────────────────────────────────
@app.route("/recommend", methods=["POST"])
def recommend():
    body = request.get_json(silent=True) or {}
    user_id = body.get("userId")
    location = body.get("location", "")
    if not user_id:
        return jsonify({"error": "userId is required"}), 400

    df = get_booking_dataframe()
    spots_df = get_all_spots(location if location else None)

    if spots_df.empty:
        return jsonify({"recommendedSpots": [], "fallback": True})

    if df.empty or user_id not in df["user_id"].values:
        popular = df.groupby("spot_id")["booking_count"].sum().reset_index() if not df.empty else pd.DataFrame(columns=["spot_id","booking_count"])
        merged = spots_df.merge(popular, left_on="id", right_on="spot_id", how="left")
        merged["booking_count"] = merged["booking_count"].fillna(0)
        top = merged.sort_values("booking_count", ascending=False).head(3)
        return jsonify({"recommendedSpots": _format_spots(top, "Popular spot in your area"), "fallback": True})

    matrix = df.pivot_table(index="user_id", columns="spot_id", values="booking_count", fill_value=0)
    n_neighbors = min(6, len(matrix))
    model = NearestNeighbors(n_neighbors=n_neighbors, metric="cosine", algorithm="brute")
    model.fit(matrix.values)
    user_idx = matrix.index.get_loc(user_id)
    user_vector = matrix.iloc[user_idx].values.reshape(1, -1)
    distances, indices = model.kneighbors(user_vector)
    similar_indices = [i for i in indices[0] if i != user_idx]
    similar_scores = matrix.iloc[similar_indices].sum(axis=0)
    already_booked = set(df[df["user_id"] == user_id]["spot_id"].tolist())
    candidate_spots = similar_scores[~similar_scores.index.isin(already_booked)].sort_values(ascending=False)
    top_spot_ids = candidate_spots.head(5).index.tolist()
    recommended = spots_df[spots_df["id"].isin(top_spot_ids)].head(3)

    if recommended.empty:
        popular = df.groupby("spot_id")["booking_count"].sum().reset_index().sort_values("booking_count", ascending=False)
        merged = spots_df.merge(popular, left_on="id", right_on="spot_id", how="left")
        merged["booking_count"] = merged["booking_count"].fillna(0)
        recommended = merged.sort_values("booking_count", ascending=False).head(3)
        return jsonify({"recommendedSpots": _format_spots(recommended, "Trending spot near you"), "fallback": True})

    return jsonify({"recommendedSpots": _format_spots(recommended, "Recommended based on your booking history"), "fallback": False})

# ── 3. Smart Price Prediction ─────────────────────────────────────────────────
@app.route("/predict-price", methods=["POST"])
def predict_price():
    body = request.get_json(silent=True) or {}
    spot_id = body.get("spotId")
    hour = body.get("hour", datetime.now().hour)
    day_of_week = body.get("dayOfWeek", datetime.now().weekday())

    try:
        conn = get_conn()
        spot_df = pd.read_sql("SELECT price_per_hour FROM parking_spot WHERE id = %s", conn, params=(spot_id,))
        conn.close()
        base_price = float(spot_df['price_per_hour'].iloc[0]) if not spot_df.empty else 30.0

        peak_hours = [8, 9, 10, 17, 18, 19, 20]
        is_peak = hour in peak_hours
        is_weekend = day_of_week in [5, 6]
        multiplier = 1.0
        if is_peak: multiplier += 0.3
        if is_weekend: multiplier += 0.2
        predicted_price = round(base_price * multiplier, 2)
        best_hour = 14
        best_price = round(base_price * 0.9, 2)

        return jsonify({
            "spotId": spot_id,
            "currentPrice": base_price,
            "predictedPrice": predicted_price,
            "isPeakHour": is_peak,
            "isWeekend": is_weekend,
            "bestTimeToPark": f"{best_hour}:00",
            "bestPrice": best_price,
            "tip": f"Park at {best_hour}:00 to save Rs.{round(predicted_price - best_price, 2)}!"
        })
    except Exception as e:
        return jsonify({"error": str(e)}), 500

# ── 4. Demand Forecasting ─────────────────────────────────────────────────────
@app.route("/demand-forecast", methods=["GET"])
def demand_forecast():
    try:
        conn = get_conn()
        df = pd.read_sql("""
            SELECT HOUR(start_time) as hour, COUNT(*) as bookings
            FROM booking_spot WHERE start_time >= DATE_SUB(NOW(), INTERVAL 30 DAY)
            GROUP BY HOUR(start_time) ORDER BY hour
        """, conn)
        conn.close()

        current_hour = datetime.now().hour
        forecast = []
        for h in range(current_hour, current_hour + 6):
            hr = h % 24
            peak = hr in [8, 9, 10, 17, 18, 19, 20]
            existing = df[df['hour'] == hr]['bookings'].values
            count = int(existing[0]) if len(existing) > 0 else 0
            forecast.append({
                "hour": f"{hr:02d}:00",
                "expectedBookings": count,
                "demandLevel": "HIGH" if peak or count > 5 else "MEDIUM" if count > 2 else "LOW",
                "recommendation": "Book early!" if peak else "Good time to park"
            })
        return jsonify({"forecast": forecast, "generatedAt": datetime.now().isoformat()})
    except Exception as e:
        return jsonify({"error": str(e)}), 500

# ── 5. Sentiment Analysis ─────────────────────────────────────────────────────
@app.route("/sentiment", methods=["POST"])
def sentiment_analysis():
    body = request.get_json(silent=True) or {}
    text = body.get("text", "").lower()

    positive_words = ["good","great","excellent","amazing","clean","safe","convenient",
                      "easy","perfect","wonderful","best","love","awesome","nice","helpful"]
    negative_words = ["bad","dirty","unsafe","difficult","expensive","far","crowded",
                      "broken","poor","worst","terrible","hate","avoid","issue","problem"]

    pos_count = sum(1 for w in positive_words if w in text)
    neg_count = sum(1 for w in negative_words if w in text)

    if pos_count > neg_count:
        sentiment, score, emoji, color = "POSITIVE", min(100, 60 + pos_count * 10), "😊", "green"
    elif neg_count > pos_count:
        sentiment, score, emoji, color = "NEGATIVE", max(0, 40 - neg_count * 10), "😞", "red"
    else:
        sentiment, score, emoji, color = "NEUTRAL", 50, "😐", "orange"

    return jsonify({
        "text": body.get("text", ""),
        "sentiment": sentiment,
        "score": score,
        "emoji": emoji,
        "color": color
    })

# ── 6. Behaviour Analytics ────────────────────────────────────────────────────
@app.route("/analytics/<int:user_id>", methods=["GET"])
def user_analytics(user_id):
    try:
        conn = get_conn()
        df = pd.read_sql("""
            SELECT b.spotid, p.location, b.estimated_price, b.duration,
                   DAYNAME(b.start_time) as day_name, HOUR(b.start_time) as hour,
                   b.start_time
            FROM booking_spot b JOIN parking_spot p ON b.spotid = p.id
            WHERE b.user_id = %s ORDER BY b.start_time DESC LIMIT 50
        """, conn, params=(user_id,))
        conn.close()

        if df.empty:
            return jsonify({"message": "No booking history found", "insights": []})

        total_spent = float(df['estimated_price'].sum())
        avg_duration = float(df['duration'].mean())
        fav_location = df['location'].mode()[0] if not df['location'].empty else "N/A"
        fav_day = df['day_name'].mode()[0] if not df['day_name'].empty else "N/A"
        fav_hour = int(df['hour'].mode()[0]) if not df['hour'].empty else 0
        total_bookings = len(df)
        avg_spend = round(total_spent / total_bookings, 2) if total_bookings > 0 else 0

        return jsonify({
            "userId": user_id,
            "totalBookings": total_bookings,
            "totalSpent": round(total_spent, 2),
            "avgDuration": round(avg_duration, 1),
            "favouriteLocation": fav_location,
            "favouriteDay": fav_day,
            "peakHour": fav_hour,
            "avgSpend": avg_spend,
            "insights": [
                f"You have made {total_bookings} bookings total",
                f"Your favourite parking spot is {fav_location}",
                f"You usually park on {fav_day}s",
                f"Your peak parking time is {fav_hour}:00",
                f"You have spent Rs.{round(total_spent, 2)} total on parking",
                f"Your average parking duration is {round(avg_duration, 1)} hours",
                f"You spend Rs.{avg_spend} per booking on average",
            ]
        })
    except Exception as e:
        return jsonify({"error": str(e)}), 500

# ── 7. Smart Notifications ────────────────────────────────────────────────────
@app.route("/notifications/<int:user_id>", methods=["GET"])
def get_notifications(user_id):
    try:
        conn = get_conn()
        df = pd.read_sql("""
            SELECT p.location, COUNT(*) as cnt
            FROM booking_spot b JOIN parking_spot p ON b.spotid = p.id
            WHERE b.user_id = %s GROUP BY p.location ORDER BY cnt DESC LIMIT 1
        """, conn, params=(user_id,))
        upcoming = pd.read_sql("""
            SELECT b.start_time, p.location FROM booking_spot b
            JOIN parking_spot p ON b.spotid = p.id
            WHERE b.user_id = %s AND b.start_time > NOW() ORDER BY b.start_time LIMIT 1
        """, conn, params=(user_id,))
        conn.close()

        notifications = []
        current_hour = datetime.now().hour

        if not df.empty:
            notifications.append({
                "type": "INFO", "icon": "📍",
                "message": f"Your favourite spot at {df.iloc[0]['location']} is available now!",
                "action": "Book Now"
            })

        if current_hour in [7, 8, 9]:
            notifications.append({"type": "WARNING", "icon": "⚡", "message": "Morning rush hour! Book now to save your spot!", "action": "View Spots"})
        elif current_hour in [17, 18, 19]:
            notifications.append({"type": "WARNING", "icon": "🚗", "message": "Evening peak hours! High demand detected.", "action": "Check Availability"})
        else:
            notifications.append({"type": "SUCCESS", "icon": "💰", "message": "Off-peak hours! Park now and save up to 20%.", "action": "Book Now"})

        if not upcoming.empty:
            notifications.append({
                "type": "REMINDER", "icon": "🔔",
                "message": f"Reminder: Booking at {upcoming.iloc[0]['location']} coming up!",
                "action": "View Booking"
            })

        return jsonify({"notifications": notifications, "count": len(notifications)})
    except Exception as e:
        return jsonify({"error": str(e), "notifications": []}), 500

if __name__ == "__main__":
    print("=" * 55)
    print("  Quick Park Assist - Enhanced AI Service v2.0")
    print("  Running on http://localhost:5000")
    print("=" * 55)
    app.run(host="0.0.0.0", port=5000, debug=False)
