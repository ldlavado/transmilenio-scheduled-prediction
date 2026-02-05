# ML Service for Scheduled Prediction

This service provides a scheduled prediction API for TransMilenio using GTFS static data.

## Training the Model

To train the model, run the following command from the root of the project:

```bash
docker-compose run --build train-model
```

This will run the training script in `src/models/train_model.py` and save the trained model to the `ml_models` volume.

## Prediction API

The prediction API is available at `http://localhost:8000`.

### `GET /predict/{route_id}/{vehicle_id}`

Returns the scheduled arrival time for a given trip on a given route, plus optional simulated delay.

**Example:**

```bash
curl http://localhost:8000/predict/TM01/1234
```

**Response:**

```json
{
  "route_id": "TM01",
  "vehicle_id": "1234",
  "scheduled_arrival_time": "2025-01-01T12:34:56",
  "predicted_delay_minutes": 0.0,
  "simulated_delay_minutes": 1.5,
  "features_used": {
    "hour_of_day": 12,
    "day_of_week": 3,
    "stop_id": "123456",
    "direction_id": 1
  },
  "model_version": "v1"
}
```

### `GET /train`

Triggers the model training process.

**Example:**

```bash
curl http://localhost:8000/train
```

**Response:**

```json
{
  "message": "Model trained successfully."
}
```
