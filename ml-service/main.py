from fastapi import FastAPI, HTTPException
from src.data.fetch_data import DataFetcher
from src.models.train_model import DelayModel
import os
import redis
import json
from datetime import datetime
import random
from kafka import KafkaConsumer
import threading
import logging

logging.basicConfig(level=logging.INFO)

app = FastAPI(title="TransMilenio Scheduled Prediction")

model = DelayModel()
redis_client = redis.Redis(host=os.getenv('REDIS_HOST', 'localhost'), port=6379, db=0)
simulated_delay_std_seconds = float(os.getenv('SIMULATED_DELAY_STD_SECONDS', '0'))

def get_kafka_consumer():
    return KafkaConsumer(
        'vehicle_positions',
        bootstrap_servers=os.getenv('KAFKA_BOOTSTRAP_SERVERS', 'kafka:9092'),
        value_deserializer=lambda x: json.loads(x.decode('utf-8')),
        auto_offset_reset='latest',
        group_id='ml-service'
    )

def parse_timestamp(raw_value):
    if isinstance(raw_value, dict):
        epoch_second = raw_value.get('epochSecond')
        if epoch_second is not None:
            return datetime.fromtimestamp(epoch_second)
    if isinstance(raw_value, list):
        if len(raw_value) >= 6:
            return datetime(
                raw_value[0],
                raw_value[1],
                raw_value[2],
                raw_value[3],
                raw_value[4],
                raw_value[5]
            )
    if isinstance(raw_value, str):
        return datetime.fromisoformat(raw_value)
    raise ValueError("Unsupported timestamp format")

@app.on_event("startup")
async def startup_event():
    """Load the model and start the Kafka consumer."""
    model_path = '/app/models/delay_model.joblib'
    if os.path.exists(model_path):
        model.load(model_path)
    else:
        # This is a fallback for when the model is not trained yet.
        # The service will not be able to make predictions until the model is trained.
        logging.warning("Model not found. Please train the model first.")

    thread = threading.Thread(target=consume_kafka_messages, daemon=True)
    thread.start()

def consume_kafka_messages():
    """Consume messages from Kafka and store them in Redis."""
    consumer = get_kafka_consumer()
    for message in consumer:
        try:
            data = message.value
            vehicle_id = data.get('vehicleId')
            if vehicle_id:
                redis_client.set(f"vehicle:{vehicle_id}", json.dumps(data))
        except Exception as exc:
            logging.exception("Failed to process Kafka message: %s", exc)

@app.get("/predict/{route_id}/{vehicle_id}")
async def predict_delay(route_id: str, vehicle_id: str):
    """Predict delay for a vehicle on a route."""
    if not model.encoders:
        raise HTTPException(status_code=503, detail="Model not trained yet.")

    data_str = redis_client.get(f"vehicle:{vehicle_id}")
    if not data_str:
        raise HTTPException(status_code=404, detail=f"No real-time data for vehicle {vehicle_id}")

    data = json.loads(data_str)
    
    # The data from kafka is camelCase, but the model expects snake_case
    data['route_id'] = data.pop('routeId')
    data['stop_id'] = data.pop('stopId')


    if data['route_id'] != route_id:
        raise HTTPException(status_code=404, detail=f"Vehicle {vehicle_id} is not on route {route_id}")

    try:
        data['timestamp'] = parse_timestamp(data['timestamp'])

        prediction = model.predict(data)

        simulated_delay_seconds = 0
        if simulated_delay_std_seconds > 0:
            simulated_delay_seconds = int(random.gauss(0, simulated_delay_std_seconds))
            if simulated_delay_seconds < 0:
                simulated_delay_seconds = 0
        
        # Prepare the feature vector used for the prediction
        features_used = {
            "hour_of_day": data['timestamp'].hour,
            "day_of_week": data['timestamp'].weekday(),
            "stop_id": data['stop_id'],
            "direction_id": data.get("directionId"), # This might not be available
        }
        
        return {
            "route_id": route_id,
            "vehicle_id": vehicle_id,
            "scheduled_arrival_time": data['timestamp'].isoformat(),
            "predicted_delay_minutes": round(prediction / 60, 2),
            "simulated_delay_minutes": round(simulated_delay_seconds / 60, 2),
            "features_used": features_used,
            "model_version": "v1" 
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {str(e)}")

@app.get("/train")
async def train_model_endpoint():
    """Train the model from historical data."""
    fetcher = DataFetcher()
    df = fetcher.fetch_historical_data()
    if not df.empty:
        global model
        model = DelayModel()
        model.train(df)
        model.save('/app/models/delay_model.joblib')
        return {"message": "Model trained successfully."}
    else:
        raise HTTPException(status_code=500, detail="Could not fetch historical data.")
