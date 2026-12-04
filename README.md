# ENFA PLAY · Plataforma Web de Matchmaking Competitivo y Torneos

Plataforma Web Progresiva (**PWA**) orientada al matchmaking competitivo anti-toxicidad (**LFG + Karma**), gestión automatizada de torneos universitarios/amateur y comunidad gamer en tiempo real para la escena chilena.  
Desarrollada para la asignatura **Capstone / Portafolio de Título (PTY4614 / APT122)**, Duoc UC — Alumno: **Jesús Villasanti**.

- **Producción (Railway Cloud):** https://enfa-play.up.railway.app

---

## Arquitectura Técnica y Stack

- **Backend (Java 21):** `com.sun.net.httpserver.HttpServer` nativo con **Virtual Threads** (`Executors.newVirtualThreadPerTaskExecutor()`), 18 manejadores REST modulares (`Front Controller`) y eventos en vivo **SSE** (`Observer`).
- **Base de Datos (PostgreSQL 3NF):** 22 tablas normalizadas en Tercera Forma Normal (`database/schema.sql`) vía JDBC + pool de conexiones **HikariCP** (`Singleton + Repository` en `GestorBaseDatos.java`), con respaldo automático **SQLite 3** en entorno local sin `DATABASE_URL`.
- **Seguridad:** Cifrado de contraseñas con **PBKDF2WithHmacSHA256** + sal aleatoria única, tokens Bearer firmados con **HmacSHA256**, control de roles (`ADMIN` / `GAMER`), `PreparedStatement` anti-SQLi y sanitización XSS (`escapeHtml`).
- **APIs e Infraestructura Cloud:** **Railway Cloud** (`Dockerfile` multi-stage `21-jdk-alpine` → `21-jre-alpine`), **Bucket S3** (avatares, banners y clips MP4 con streaming HTTP `206`), **Discord OAuth2**, **Google Gemini AI** (con respaldo algorítmico local) y **Brevo Email API**.
- **Frontend (PWA Móvil & Desktop):** HTML5, CSS3 responsive (`@media` 960px / 720px, barra inferior fija móvil y `safe-area-inset-bottom`), JavaScript ES6+ (`Fetch API`, `EventSource`, Service Worker `sw.js`).

---

## Pruebas de Calidad y Rendimiento

- **Pruebas Funcionales y Seguridad:** `9 / 9` Smoke Tests aprobados (`200 OK` en rutas públicas, `401`/`403` en rutas protegidas).
- **Pruebas de Carga y Estrés:** Escalamiento progresivo a **100, 300 y 1,000 usuarios simultáneos** (`6,000` peticiones concurrentes, **`1,110.5 req/s`**, **`100%` de éxito y `0` errores `5xx`**).

---

## Cómo Ejecutar Localmente

El proyecto incluye los drivers JDBC en `lib/` (`postgresql`, `HikariCP`, `sqlite-jdbc`, `slf4j`). Sin configurar `.env`, arranca automáticamente con SQLite local:

- **Windows (PowerShell):**
  ```powershell
  .\run.ps1
  ```
- **Docker / PostgreSQL local:**
  ```bash
  docker compose up -d
  ```
  Configura `DATABASE_URL` en `.env` tomando `.env.example` como plantilla.

---

## Estructura del Repositorio

```text
ProyectoFinal/
├── Dockerfile                 # Build multi-stage Java 21 Alpine para Railway Cloud
├── docker-compose.yml         # PostgreSQL 16 Alpine para desarrollo local
├── .env.example               # Plantilla de variables de entorno (BD, S3, Gemini, Discord, Brevo)
├── database/
│   ├── schema.sql             # Esquema DDL en Tercera Forma Normal (22 tablas)
│   └── seed_data.sql          # Datos iniciales de prueba (ON CONFLICT DO NOTHING)
├── lib/                       # Drivers JDBC locales (PostgreSQL, HikariCP, SQLite, SLF4J)
├── public/                    # Frontend Web PWA (HTML5, CSS3 responsive, JS ES6+, sw.js)
├── src/com/playmatch/         # Backend Java 21 (ServidorPlayMatch, modelo, repositorio, util)
├── Fase_1/                    # Evidencias Grupales e Individuales de Fase 1
├── Fase_2/                    # Evidencias Grupales, Individuales y de Proyecto (Sistema/BD) de Fase 2
├── Fase_3/                    # Presentación final (Evidencias_Grupales) y Reflexión (Evidencias_Individuales)
├── run.bat                    # Script de inicio automático (Windows)
└── run.ps1                    # Script de inicio en PowerShell
```
