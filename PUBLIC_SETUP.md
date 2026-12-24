# Roomit local setup

1. Copy `backend/src/main/resources/application.example.yml` to application.yml in the same directory. Set DB_USERNAME, DB_PASSWORD and JWT_SECRET in the backend environment. Use a fresh random JWT secret of at least 64 bytes.
2. For AI or push notifications, copy secrets.example.yml to secrets.yml and set GPT_BASE_URL (OpenAI-compatible endpoint), GPT_API_KEY and FCM_CREDENTIALS_PATH as needed. Keep the Firebase service account file outside the repository.
3. Place your own Firebase Android configuration at front/app/google-services.json. Set MAPS_API_KEY in front/local.properties.
4. The Android emulator uses http://10.0.2.2:8080/ by default. For a physical device override ROOMIT_BASE_URL in your user-level Gradle properties.

Use a disposable local database for SQL demos. Register a dedicated account in the app. Before running order_period_sample.sql, set @demo_login_id to that account’s login ID in the same MySQL session.
