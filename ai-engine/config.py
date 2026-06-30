"""
AI Engine Configuration (PHASE 3)

Manages all configuration settings for the Flask-based AI service
"""

import os
from pathlib import Path
from dotenv import load_dotenv

# Load environment variables from .env file
load_dotenv()


class Config:
    """Base configuration for the AI Engine"""
    
    # Flask Configuration
    DEBUG = os.getenv('DEBUG', 'False').lower() == 'true'
    FLASK_ENV = os.getenv('FLASK_ENV', 'development')
    SECRET_KEY = os.getenv('SECRET_KEY', 'dev-secret-key-change-in-production')
    
    # Server Configuration
    HOST = os.getenv('HOST', '0.0.0.0')
    PORT = int(os.getenv('PORT', 5000))
    
    # Model Configuration
    BASE_DIR = Path(__file__).resolve().parent
    MODEL_PATH = BASE_DIR / 'models' / 'stock_model.pkl'
    LSTM_MODEL_PATH = BASE_DIR / 'models' / 'lstm_model.h5'
    DATA_PATH = BASE_DIR / 'dataset' / 'stock_data.csv'
    TRAINING_REPORT = BASE_DIR / 'models' / 'training_report.json'
    
    # Model Settings
    MODEL_TYPE = os.getenv('MODEL_TYPE', 'linear_regression')  # Options: linear_regression, lstm, ensemble
    LOOKBACK_DAYS = int(os.getenv('LOOKBACK_DAYS', 30))
    PREDICT_DAYS = int(os.getenv('PREDICT_DAYS', 1))
    
    # API Configuration
    ALPHA_VANTAGE_KEY = os.getenv('ALPHA_VANTAGE_KEY', '')
    NEWS_API_KEY = os.getenv('NEWS_API_KEY', '')
    SPRING_BOOT_URL = os.getenv('SPRING_BOOT_URL', 'http://localhost:8081')
    
    # Training Configuration
    TRAINING_TEST_SPLIT = float(os.getenv('TRAINING_TEST_SPLIT', 0.2))
    TRAINING_EPOCHS = int(os.getenv('TRAINING_EPOCHS', 50))
    TRAINING_BATCH_SIZE = int(os.getenv('TRAINING_BATCH_SIZE', 32))
    TRAINING_VALIDATION_SPLIT = float(os.getenv('TRAINING_VALIDATION_SPLIT', 0.2))
    
    # Performance Thresholds
    MIN_CONFIDENCE_SCORE = float(os.getenv('MIN_CONFIDENCE_SCORE', 50.0))
    MAX_VOLATILITY_THRESHOLD = float(os.getenv('MAX_VOLATILITY_THRESHOLD', 10.0))
    
    # Logging Configuration
    LOG_LEVEL = os.getenv('LOG_LEVEL', 'INFO')
    LOG_FILE = BASE_DIR / 'logs' / 'ai_engine.log'
    
    # Cache Configuration
    CACHE_ENABLED = os.getenv('CACHE_ENABLED', 'False').lower() == 'true'
    CACHE_TIMEOUT = int(os.getenv('CACHE_TIMEOUT', 3600))
    
    # CORS Configuration
    CORS_ALLOWED_ORIGINS = os.getenv('CORS_ALLOWED_ORIGINS', 'http://localhost:8081,http://localhost:3000').split(',')
    
    @classmethod
    def ensure_directories(cls):
        """Ensure all required directories exist"""
        cls.MODEL_PATH.parent.mkdir(parents=True, exist_ok=True)
        cls.DATA_PATH.parent.mkdir(parents=True, exist_ok=True)
        cls.LOG_FILE.parent.mkdir(parents=True, exist_ok=True)


class DevelopmentConfig(Config):
    """Development Configuration"""
    DEBUG = True
    TESTING = False
    FLASK_ENV = 'development'


class ProductionConfig(Config):
    """Production Configuration"""
    DEBUG = False
    TESTING = False
    FLASK_ENV = 'production'
    # In production, ensure these are set via environment variables
    SECRET_KEY = os.getenv('SECRET_KEY', 'change-this-in-production')


class TestingConfig(Config):
    """Testing Configuration"""
    DEBUG = True
    TESTING = True
    FLASK_ENV = 'testing'
    # Use in-memory database or test database for testing
    DATA_PATH = None


def get_config():
    """Get configuration based on environment"""
    env = os.getenv('FLASK_ENV', 'development')
    
    if env == 'production':
        return ProductionConfig
    elif env == 'testing':
        return TestingConfig
    else:
        return DevelopmentConfig


# Initialize configuration
config = get_config()
config.ensure_directories()
