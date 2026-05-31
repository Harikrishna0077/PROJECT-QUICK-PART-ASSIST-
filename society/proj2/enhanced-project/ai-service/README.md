# Quick Park Assist — AI Recommendation Service

## Setup & Run

```bash
cd ai-service
pip install -r requirements.txt
python app.py
```

Service starts on **http://localhost:5000**

## Environment Variables (optional override)
| Variable | Default |
|----------|---------|
| DB_HOST  | localhost |
| DB_PORT  | 3306 |
| DB_NAME  | quick_park_assist |
| DB_USER  | root |
| DB_PASS  | root |

## Endpoints
| Method | URL | Description |
|--------|-----|-------------|
| GET  | /health    | Health check |
| POST | /recommend | Get AI recommendations |

## POST /recommend — Sample Request
```json
{ "userId": 1, "location": "Chennai" }
```

## Sample Response
```json
{
  "fallback": false,
  "recommendedSpots": [
    {
      "id": 3,
      "location": "Chennai",
      "spotLocation": "Block A",
      "pricePerHour": 50.0,
      "spotType": "CAR_SPOT",
      "reason": "Recommended based on your booking history"
    }
  ]
}
```
