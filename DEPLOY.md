# Deployment Guide — Offline UPI (E.D.I.T.H.)

## Option A: One-Click Render Blueprint (`render.yaml`)

1. Push this repo to GitHub (already on `main`).
2. Go to [Render](https://render.com) → **New +** → **Blueprint** → select this repository.
3. Render automatically reads `render.yaml` and creates:
   - `offline-upi-db` (PostgreSQL, free tier)
   - `offline-upi-backend` (Docker Spring Boot API, health check `/actuator/health`)
   - `offline-upi-frontend` (Vite React static site with SPA rewrite)
4. Fill in the prompted environment variables:
   - On **`offline-upi-backend`**:
     - `CORS_ALLOWED_ORIGINS`: `https://<your-frontend-url>.onrender.com`
     - `SERVER_RSA_KEY` *(optional)*: paste contents of local `keys/server_rsa.key` so offline packets survive container restarts.
   - On **`offline-upi-frontend`**:
     - `VITE_API_BASE_URL`: `https://<your-backend-url>.onrender.com/api`
     - `VITE_WS_URL`: `https://<your-backend-url>.onrender.com/ws`
5. Redeploy the frontend once env vars are saved (Vite bakes `VITE_*` variables at build time).

---

## Option B: Render (Backend + DB) + Vercel (Frontend)

1. Deploy `offline-upi-db` and `offline-upi-backend` on Render (skip `offline-upi-frontend` if using Vercel).
2. Import this repo in [Vercel](https://vercel.com):
   - **Root Directory:** `frontend`
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist`
   - **Environment Variables:**
     - `VITE_API_BASE_URL` = `https://<your-backend-url>.onrender.com/api`
     - `VITE_WS_URL` = `https://<your-backend-url>.onrender.com/ws`
3. SPA routing is already configured via `frontend/vercel.json`.
4. Set `CORS_ALLOWED_ORIGINS` on Render backend to your exact Vercel URL (comma-separated for multiple domains, no trailing slash).

---

## Backend Environment Variables

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Yes | `dev` | Set to `prod` in production |
| `PORT` | Auto | `8080` | Injected automatically by Render/Railway |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | Yes | `localhost:5432/offline_upi_simple` | PostgreSQL connection details |
| `DB_URL` | Optional | built from above | Full JDBC URL override (`jdbc:postgresql://...`) |
| `DB_USER` / `DB_PASSWORD` | Yes | `upi_user` / `upi_password` | Database credentials |
| `JWT_SECRET` | Yes | dev placeholder | Random secret (min 32 characters) |
| `CORS_ALLOWED_ORIGINS` | Yes | `http://localhost:3000` | Comma-separated frontend origins (REST + WebSocket) |
| `SERVER_RSA_KEY` | Optional | auto-generated | Contents of `keys/server_rsa.key` for persistent RSA keypair |

## Demo Accounts (auto-seeded on first boot)

All accounts use password `demo1234`:
- `alice@demo.com` (`alice@demo`, ₹5,000 balance, ₹500 offline quota)
- `bob@demo.com` (`bob@demo`, ₹1,000 balance, ₹500 offline quota)
- `carol@demo.com` (`carol@demo`, ₹2,500 balance, ₹500 offline quota)
- `admin@demo.com` (`admin@demo`, `ADMIN` role)

## Health Check & API Docs

- Health check: `GET /actuator/health` → `{"status":"UP"}`
- Swagger UI: `/swagger-ui.html`

## Notes

- Free-tier Render backends spin down after inactivity; the first request may take 30–60 seconds to wake up.
- Never commit `keys/server_rsa.key` or `.env` files (both are gitignored / dockerignored).
