# Quick Park Assist — with AI Recommendations

## What's New (AI Module)
- **Python Flask microservice** (`ai-service/app.py`) using KNN Collaborative Filtering
- **RecommendationController** — `/api/recommendations` REST endpoint
- **RecommendationServiceImpl** — calls Flask from Spring Boot via RestTemplate
- **AppConfig** — RestTemplate bean
- **myBookingSpot.html** — updated with "AI Recommendations" panel

## How to Run

### Step 1 — Start MySQL
Make sure MySQL is running and `quick_park_assist` database exists.

### Step 2 — Start the AI Service (Python)
```bash
cd ai-service
pip install -r requirements.txt
python app.py
```
AI service starts at: http://localhost:5000

### Step 3 — Start Spring Boot
```bash
./mvnw spring-boot:run
```
Or run from IntelliJ IDEA.
App starts at: http://localhost:8081

### Step 4 — Use the App
1. Register / Login as a VEHICLE_OWNER
2. Go to Booking page
3. See AI Recommendations panel at the top
4. Click any recommended spot to auto-fill the form

## AI Service Endpoints
| Method | URL | Description |
|--------|-----|-------------|
| GET  | /health    | Health check |
| POST | /recommend | Get recommendations |

## Files Added/Modified
| File | Change |
|------|--------|
| `ai-service/app.py` | NEW — Python Flask KNN service |
| `ai-service/requirements.txt` | NEW — Python dependencies |
| `src/.../config/AppConfig.java` | NEW — RestTemplate bean |
| `src/.../service/IRecommendationService.java` | NEW — Interface |
| `src/.../serviceImpl/RecommendationServiceImpl.java` | NEW — Implementation |
| `src/.../controller/RecommendationController.java` | NEW — REST endpoint |
| `src/.../templates/myBookingSpot.html` | MODIFIED — AI panel added |
| `src/.../resources/application.properties` | MODIFIED — ai.service.url added |
