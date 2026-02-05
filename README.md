# TransMilenio Scheduled Transit Prediction API

This README is bilingual. The English section is first, followed by Spanish.

---

# English

This project delivers an API for scheduled transit predictions using TransMilenio GTFS static data. Because there is no GTFS-RT feed available, the system emits scheduled stop times as event streams, caches the latest scheduled event per trip, and serves predictions based on those scheduled timestamps. The entire system is containerized using Docker for easy deployment and management.

## Project Overview

The core objective is to provide schedule-aware predictions and a streaming interface that behaves like real-time. The system ingests GTFS static data, emits scheduled events into Kafka, stores historical information, and exposes a prediction API based on those scheduled timestamps.

## Architecture and Data Flow

The solution is built upon a microservices architecture, orchestrated with Docker Compose, involving both Java and Python services interacting with various data stores and a streaming platform.

1.  **GTFS Static Schedule Emission (Java App Service):**
    *   The **Java App Service**, built with Spring Boot, acts as the primary data ingress point.
    *   It loads GTFS static data into PostgreSQL on startup.
    *   It periodically emits scheduled stop times (based on the current date and time window) into a **Kafka** topic named `vehicle_positions`.
    *   These scheduled events are also persisted in **PostgreSQL** for historical analysis and cached in **Redis** for quick retrieval by the prediction service.

2.  **Streaming Data Processing & Prediction (Python ML Service):**
    *   The **Python ML Service**, implemented with FastAPI, serves two main functions: consuming scheduled events and exposing predictions.
    *   It includes a background Kafka consumer that subscribes to the `vehicle_positions` topic.
    *   Messages consumed from Kafka are deserialized and immediately stored in **Redis** (keyed by `vehicle_id`) to maintain an up-to-date cache of the latest known position and status for each active bus. This ensures predictions are based on the freshest possible data.
    *   The service also exposes a `/predict/{route_id}/{vehicle_id}` API endpoint. When queried, this endpoint retrieves the latest scheduled event from Redis, constructs a feature vector, and returns the scheduled arrival time. A simulated delay can be enabled via `SIMULATED_DELAY_STD_SECONDS`.

3.  **Model Training and Persistence:**
    *   The prediction model is developed using Python's `scikit-learn` library (e.g., RandomForestRegressor).
    *   Model training is performed offline using scheduled vehicle position data retrieved from the **PostgreSQL** database. Features such as `route_id`, `vehicle_id`, `stop_id`, `latitude`, `longitude`, and time-based features (hour of day, day of week) are engineered from this historical data.
    *   Once trained, the model (along with its encoders) is serialized and persisted to disk (e.g., using `joblib`) within the `ml-service` container at `/app/models/delay_model.joblib`. This persistent storage ensures the model is loaded efficiently at service startup without requiring retraining.
    *   A dedicated `train-model` Docker Compose service is provided to facilitate explicit model retraining.

## Key Technologies Used

*   **Java 17 & Spring Boot:** Powers the robust and scalable schedule emission microservice.
*   **Python & FastAPI:** Provides a high-performance, asynchronous web framework for the ML prediction API and Kafka consumption.
*   **PostgreSQL:** Serves as the reliable, ACID-compliant database for long-term storage of GTFS static and real-time data.
*   **Redis:** Utilized as a high-speed cache for real-time vehicle positions, enabling low-latency predictions.
*   **Kafka:** Acts as the central nervous system for real-time data streaming between the Java ingestion service and the Python ML service.
*   **Zookeeper:** Supports Kafka for distributed coordination and metadata management.
*   **Scikit-learn & Pandas:** Fundamental Python libraries for machine learning model development, data manipulation, and feature engineering.
*   **Docker & Docker Compose:** Containerizes all services and defines their interactions, simplifying deployment and ensuring environment consistency.

## How to Run

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/ldlavado/transmilenio-scheduled-prediction.git
    cd transmilenio-scheduled-prediction
    ```
2.  **Prepare GTFS Static Data:**
    Unzip the TransMilenio GTFS dataset and place the contents under `data/gtfs_static/transmilenio`. You can override the path with the `GTFS_STATIC_PATH` environment variable.
    **Note:** The GTFS dataset is large and is not versioned in this repository. Download it separately from the official portal.
3.  **Build and Run the Application:**
    Ensure Docker is running, then execute:
    ```bash
    docker-compose up --build -d
    ```
    This command builds the necessary Docker images, creates the containers for all services (including PostgreSQL, Kafka, Redis, Java app, and ML service), and starts them in detached mode.

4.  **Optional Schedule Controls:**
    *   `GTFS_STATIC_PATH`: Override the GTFS static folder path (default `data/gtfs_static/transmilenio`).
    *   `SCHEDULE_TIMEZONE`: Timezone for schedule emission (default `America/Bogota`).
    *   `SCHEDULE_WINDOW_MINUTES`: Emission window size in minutes (default `2`).
    *   `SCHEDULE_REFERENCE_DATE`: Force a specific service date (default empty, uses today).
    *   `SCHEDULE_REFERENCE_TIME`: Force a specific time window start (default empty, uses now).
    *   `SIMULATED_DELAY_STD_SECONDS`: Standard deviation for simulated delay in seconds (default `0`).

## Model Training

The predictive model requires training on historical data.

*   **Train the Model (Initial/Manual Retraining):**
    You can trigger model training in two ways:
    -   **Via API Endpoint:**
        Send a GET request to the ML service's `/train` endpoint. This is useful for on-demand retraining once the services are up:
        ```bash
        curl http://localhost:8000/train
        ```
    -   **Via Docker Compose Service:**
        Run the dedicated `train-model` service. This is ideal for initial training or script-driven retraining workflows:
        ```bash
        docker-compose run --build train-model
        ```
        This command will build the `ml-service` image (if not already built), execute the training script (`src/models/train_model.py`), and save the trained model to the `ml_models` Docker volume, making it accessible to the live `ml-service` container.

*   **Continuous Model Improvement (Optional):**
    You can retrain periodically as more scheduled events are emitted and stored in PostgreSQL.

## Using the Prediction API

Once the ML service is running and a model has been trained, you can query the prediction API.

*   **Prediction Endpoint:**
    ```bash
    GET http://localhost:8000/predict/{route_id}/{vehicle_id}
    ```
*   `route_id`: The ID of the route (e.g., "TM01").
    *   `vehicle_id`: The unique identifier for the specific bus (e.g., "1234").

*   **Example Request:**
    ```bash
    curl http://localhost:8000/predict/TM01/1234
    ```

*   **Example Success Response (JSON):**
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

*   **Error Responses:**
    *   `404 Not Found`: If no recent real-time data is available for the specified vehicle or if the vehicle is not on the given route.
    *   `503 Service Unavailable`: If the prediction model has not yet been trained or loaded.
    *   `500 Internal Server Error`: For unexpected prediction errors.

## Running Tests

To execute the unit and integration tests for the ML service, use the dedicated Docker Compose test service:

```bash
docker-compose run test
```

## Quick Manual Test

1.  **Ensure scheduled events are emitting:**
    ```bash
    docker compose logs -f app | head -n 50
    ```

2.  **List recent trips in Redis (latest scheduled events):**
    ```bash
    docker exec -it transmilenio-scheduled-prediction-redis-1 redis-cli keys "vehicle:*" | head -n 5
    ```

3.  **Resolve `route_id` for a given `trip_id`:**
    ```bash
    docker exec -it transmilenio-scheduled-prediction-postgres-1 psql -U postgres -d postgres -c "select trip_id, route_id from trip where trip_id = 'YOUR_TRIP_ID';"
    ```

4.  **Call the prediction API:**
    ```bash
    curl http://localhost:8000/predict/YOUR_ROUTE_ID/YOUR_TRIP_ID
    ```

## Simulation Notes

- Simulated delay is sampled from a normal distribution and clamped to zero (no negative delays).
- To apply a new simulation value, update `SIMULATED_DELAY_STD_SECONDS` and recreate the `ml-service` container:
  ```bash
  sudo docker compose up -d --force-recreate ml-service
  ```

---

# Español

Este proyecto ofrece una API de predicción basada en horarios usando GTFS estático de TransMilenio. Como no hay GTFS-RT, el sistema emite eventos programados, cachea el último evento por viaje y sirve predicciones basadas en esas marcas de tiempo. Todo está containerizado con Docker.

## Resumen del Proyecto

El objetivo principal es ofrecer predicciones basadas en horario y un stream de eventos que se comporta como tiempo real. El sistema ingiere GTFS estático, emite eventos a Kafka, guarda histórico en PostgreSQL y expone una API de predicción.

## Arquitectura y Flujo de Datos

1.  **Emisión de horarios programados (Servicio Java):**
    *   El servicio Java (Spring Boot) carga GTFS estático en PostgreSQL.
    *   Emite eventos programados en el topic `vehicle_positions` de Kafka.
    *   También guarda esos eventos en PostgreSQL y en Redis para consultas rápidas.

2.  **Procesamiento y Predicción (Servicio Python):**
    *   El servicio ML (FastAPI) consume Kafka y escribe el último evento por viaje en Redis.
    *   Expone `/predict/{route_id}/{vehicle_id}` para devolver la hora programada y un delay simulado opcional.

3.  **Entrenamiento del modelo:**
    *   Se entrena con datos programados (no retrasos reales).
    *   El modelo se guarda en `/app/models/delay_model.joblib`.
    *   Hay un servicio `train-model` para reentrenar.

## Tecnologías

*   Java 17 y Spring Boot
*   Python y FastAPI
*   PostgreSQL
*   Redis
*   Kafka y Zookeeper
*   Scikit-learn y Pandas
*   Docker y Docker Compose

## Cómo Ejecutar

1.  **Clonar el repositorio:**
    ```bash
    git clone https://github.com/ldlavado/transmilenio-scheduled-prediction.git
    cd transmilenio-scheduled-prediction
    ```
2.  **Preparar GTFS estático:**
    Descomprime el GTFS de TransMilenio y colócalo en `data/gtfs_static/transmilenio`.
    Puedes cambiar la ruta con `GTFS_STATIC_PATH`.
    **Nota:** El dataset GTFS es grande y no se versiona en este repositorio. Descárgalo por separado desde el portal oficial.
3.  **Levantar servicios:**
    ```bash
    docker-compose up --build -d
    ```

## Entrenamiento del Modelo

*   **Entrenar manualmente:**
    ```bash
    curl http://localhost:8000/train
    ```
    o
    ```bash
    docker-compose run --build train-model
    ```

## Usar la API

*   **Endpoint:**
    ```bash
    GET http://localhost:8000/predict/{route_id}/{vehicle_id}
    ```

*   **Ejemplo:**
    ```bash
    curl http://localhost:8000/predict/TM01/1234
    ```

*   **Respuesta ejemplo:**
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

## Controles de Configuración (Opcionales)

*   `GTFS_STATIC_PATH`: Ruta del GTFS estático (default `data/gtfs_static/transmilenio`).
*   `SCHEDULE_TIMEZONE`: Zona horaria (default `America/Bogota`).
*   `SCHEDULE_WINDOW_MINUTES`: Ventana de emisión en minutos (default `2`).
*   `SCHEDULE_REFERENCE_DATE`: Forzar fecha de servicio (default vacío, usa hoy).
*   `SCHEDULE_REFERENCE_TIME`: Forzar hora base (default vacío, usa la hora actual).
*   `SIMULATED_DELAY_STD_SECONDS`: Desviación estándar del delay simulado en segundos (default `0`).

## Prueba Manual Rápida

1.  **Verificar emisión de eventos:**
    ```bash
    docker compose logs -f app | head -n 50
    ```

2.  **Listar viajes recientes en Redis:**
    ```bash
    docker exec -it transmilenio-scheduled-prediction-redis-1 redis-cli keys "vehicle:*" | head -n 5
    ```

3.  **Resolver `route_id` desde `trip_id`:**
    ```bash
    docker exec -it transmilenio-scheduled-prediction-postgres-1 psql -U postgres -d postgres -c "select trip_id, route_id from trip where trip_id = 'YOUR_TRIP_ID';"
    ```

4.  **Llamar la API:**
    ```bash
    curl http://localhost:8000/predict/YOUR_ROUTE_ID/YOUR_TRIP_ID
    ```

## Notas de Simulación

- El delay simulado se muestrea con distribución normal y se clamp a cero (sin negativos).
- Para aplicar un nuevo valor, cambia `SIMULATED_DELAY_STD_SECONDS` y recrea el contenedor:
  ```bash
  sudo docker compose up -d --force-recreate ml-service
  ```
