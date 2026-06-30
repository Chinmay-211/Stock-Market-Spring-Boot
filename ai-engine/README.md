# AI Engine - Stock Market Prediction Service (PHASE 3 & 4)

## Overview

This is a Flask-based Python service that provides AI-powered stock price predictions and sentiment analysis for the Stock Market Spring Boot application.

**Current Implementation**: Linear Regression Baseline
**Future Plans**: LSTM, Ensemble Models, Advanced NLP

## Features

- ✅ Real-time stock price predictions
- ✅ Confidence scoring with volatility analysis
- ✅ Trend detection (BULLISH/BEARISH/NEUTRAL)
- ✅ Buy/Hold/Sell recommendations
- ✅ Financial-lexicon sentiment analysis on news articles
- ✅ Model training and retraining
- ✅ CORS-enabled for Spring Boot integration

## Quick Start

### 1. Setup Virtual Environment

```bash
cd ai-engine
python -m venv .venv

# On Windows:
.venv\Scripts\activate

# On macOS/Linux:
source .venv/bin/activate
```

### 2. Install Dependencies

```bash
pip install -r requirements.txt
```

### 3. Configure Environment (Optional)

Copy `.env.example` to `.env` and customize settings:

```bash
cp .env.example .env
```

Edit `.env` with your configuration:
- `FLASK_ENV=development` (or `production`)
- `ALPHA_VANTAGE_KEY=your-key-here`
- `SPRING_BOOT_URL=http://localhost:8081`

### 4. Run the Service

```bash
python app.py
```

The service will start on `http://localhost:5000`

## API Endpoints

### Health Check

**Request:**
```
GET /health
```

**Response:**
```json
{
  "status": "UP",
  "service": "stock-ai-engine",
  "model": "linear-regression-baseline",
  "timestamp": "2026-05-07T08:51:24+00:00"
}
```

### Price Prediction

**Request:**
```
POST /predict
Content-Type: application/json

{
  "symbol": "AAPL",
  "days": 1,
  "current_price": 182.41,
  "history": [
    {
      "date": "2026-05-01",
      "close": 180.50
    },
    {
      "date": "2026-05-02",
      "close": 182.41
    }
  ]
}
```

**Response:**
```json
{
  "symbol": "AAPL",
  "current_price": 182.41,
  "predicted_price": 185.23,
  "confidence_score": 72.45,
  "trend": "BULLISH",
  "recommendation": "BUY",
  "price_change_predicted": 2.82,
  "percentage_change": 1.55,
  "model_type": "FLASK_LINEAR_REGRESSION",
  "prediction_date": "2026-05-08",
  "analysis": "Predicted using linear regression over 30 price points. Trend is bullish with 72.45% confidence."
}
```

### Sentiment Analysis

**Request:**
```
POST /sentiment
Content-Type: application/json

{
  "articles": [
    {
      "headline": "Apple stock surges on strong earnings",
      "content": "Apple reported record profits...",
      "source": "Reuters"
    }
  ]
}
```

**Response:**
```json
{
  "articles_analyzed": 1,
  "results": [
    {
      "headline": "Apple stock surges on strong earnings",
      "sentiment_score": 0.85,
      "sentiment_label": "POSITIVE",
      "confidence": 0.72,
      "model_type": "FINANCIAL_LEXICON_SENTIMENT"
    }
  ],
  "timestamp": "2026-05-07T08:51:24+00:00"
}
```

### Model Retraining

**Request:**
```
POST /retrain
```

**Response:**
```json
{
  "status": "completed",
  "model": "linear-regression-baseline",
  "updated_at": "2026-05-07T08:51:24+00:00",
  "notes": "Baseline model is stateless and uses request-time historical price data."
}
```

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `FLASK_ENV` | development | Flask environment (development/production/testing) |
| `DEBUG` | False | Enable debug mode |
| `HOST` | 0.0.0.0 | Flask server host |
| `PORT` | 5000 | Flask server port |
| `MODEL_TYPE` | linear_regression | ML model type |
| `LOOKBACK_DAYS` | 30 | Days of historical data for predictions |
| `PREDICT_DAYS` | 1 | Days ahead to predict |
| `SPRING_BOOT_URL` | http://localhost:8081 | Spring Boot backend URL |
| `CORS_ALLOWED_ORIGINS` | http://localhost:8081 | Allowed CORS origins |

## Project Structure

```
ai-engine/
├── app.py                 # Main Flask application
├── config.py             # Configuration management
├── train.py              # Model training script
├── requirements.txt      # Python dependencies
├── .env.example          # Environment variables template
├── models/               # Trained model storage
│   └── training_report.json
├── dataset/              # Training data
│   └── stock_data.csv
├── logs/                 # Application logs
└── README.md            # This file
```

## Integration with Spring Boot

The Spring Boot application calls this AI service through `AiPredictionService`:

```java
// From Spring Boot:
RestTemplate aiServiceRestTemplate.postForObject(
    "http://localhost:5000/predict",
    predictionRequest,
    StockPredictionResponse.class
)
```

## Model Information

### Linear Regression Baseline (Current)

- **Algorithm**: Linear regression with least squares fitting
- **Input**: Historical closing prices
- **Output**: Predicted next-day price with confidence score
- **Advantages**: Fast, no training required, works with minimal data
- **Limitations**: Assumes linear trends, doesn't capture complex patterns

### Future Models (Planned)

1. **LSTM Neural Network**: Better for capturing time-series patterns
2. **Ensemble Methods**: Combine multiple models for better accuracy
3. **Advanced NLP**: Real sentiment analysis for news articles

## Troubleshooting

### Port Already in Use

If port 5000 is already in use:

```bash
# Change port in .env
PORT=5001

# Or via environment variable
set PORT=5001  # Windows
export PORT=5001  # macOS/Linux
```

### Module Import Errors

Ensure all dependencies are installed:

```bash
pip install -r requirements.txt --upgrade
```

### CORS Issues

Check that `CORS_ALLOWED_ORIGINS` includes your Spring Boot URL:

```python
# In .env
CORS_ALLOWED_ORIGINS=http://localhost:8081,http://localhost:3000
```

## Development Notes

- The baseline model is **stateless** - it doesn't store state between requests
- All predictions use `request-time` historical price data
- Confidence scores account for data size and volatility
- Sentiment analysis uses a financial keyword lexicon and returns scores on a `-1.0` to `1.0` scale

## Testing the API

### Using curl

```bash
# Health check
curl http://localhost:5000/health

# Predict price
curl -X POST http://localhost:5000/predict \
  -H "Content-Type: application/json" \
  -d '{
    "symbol": "AAPL",
    "current_price": 150.0,
    "history": [{"close": 149.5}, {"close": 150.0}]
  }'
```

### Using Python requests

```python
import requests

response = requests.post(
    'http://localhost:5000/predict',
    json={
        'symbol': 'AAPL',
        'current_price': 150.0,
        'history': [
            {'close': 149.5},
            {'close': 150.0}
        ]
    }
)
print(response.json())
```

## Performance

- **Prediction Time**: ~100ms per request
- **Max Concurrent Requests**: Limited by Python/Flask (recommend Gunicorn for production)
- **Memory Usage**: ~150MB base + ~50MB per model

## Production Deployment

For production, use a proper WSGI server:

```bash
# Install Gunicorn
pip install gunicorn

# Run with Gunicorn
gunicorn -w 4 -b 0.0.0.0:5000 app:app
```

## License

Part of the Stock Market AI Platform project.
