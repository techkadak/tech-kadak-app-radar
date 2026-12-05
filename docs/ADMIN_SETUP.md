# Secure Admin Setup

1. Never hardcode admin passwords or AI keys inside the Android app.
2. On your backend server, set `JWT_SECRET`, `VAULT_MASTER_KEY`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` (and optionally `ADMIN_TOTP_SECRET` for 2FA).
3. Start the backend (`npm start`), then enter your backend HTTPS URL in **TechKadak → Settings → Backend Server URL**.
4. Open **Settings → Admin Login** and authenticate with your admin email, password, and optional 2FA code.
5. Configure your OpenAI-compatible or Google Gemini AI provider in **Admin → AI Config** — API keys are encrypted at rest with AES-256-GCM on the server and never returned to clients.
