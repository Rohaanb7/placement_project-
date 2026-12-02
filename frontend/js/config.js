// Automatically uses /api when served from the Spring Boot backend (http://localhost:8080),
// or falls back to http://localhost:8080/api when opened from a separate static server (e.g., port 5500).
// For separate production deployment, set window.APP_API_BASE_URL or replace the fallback URL below.
const API_BASE_URL = window.APP_API_BASE_URL ||
    (window.location.port === "8080" ? "/api" : "http://localhost:8080/api");
