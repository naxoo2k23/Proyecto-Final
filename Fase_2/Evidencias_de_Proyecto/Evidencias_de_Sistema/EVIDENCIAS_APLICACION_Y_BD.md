# Evidencias de Sistema · Aplicación y Base de Datos (Fase 2)

Este documento reúne las evidencias técnicas de implementación de la **Aplicación (Backend + Frontend)** y la **Base de Datos Relacional (3NF)** desarrolladas para la **Fase 2** del proyecto **PlayMatch (ENFA PLAY)**.

---

## 1. Evidencias de Aplicación (Backend Java + Frontend Web)

### Backend Java 21 (`src/com/playmatch/`)
- **Servidor HTTP y Enrutamiento Modular:** `src/com/playmatch/ServidorPlayMatch.java` implementa `HttpServer` nativo con manejadores REST desacoplados (`/api/auth`, `/api/players`, `/api/tournaments`, `/api/lobbies`, `/api/chat`, `/api/games`, `/api/health`) y respuestas HTTP semánticas (`200`, `201`, `400`, `401`, `409`).
- **Modelos de Dominio POJO:** `src/com/playmatch/modelo/` (`Usuario.java`, `PerfilJugador.java`, `Torneo.java`, `PartidaTorneo.java`, `MensajeChat.java`).
- **Seguridad y Utilidades:** `src/com/playmatch/util/SeguridadUtil.java` y `JsonUtils.java`.

![Servidor Web y Rutas Modulares](code_server.png)

### Frontend Web SPA (`public/`)
- **Autenticación desacoplada:** `public/login.html` y `public/registro.html` con persistencia condicional (`localStorage` vs `sessionStorage`).
- **Dashboard Principal y Guardia de Rutas:** `public/index.html`, `public/css/style.css`, `public/js/api.js` (cliente REST asíncrono) y `public/js/app.js` (Auth Guard, sanitización XSS con `escapeHtml()` y flujo en tiempo real).

![Cliente Frontend y Tiempo Real](code_frontend.png)

---

## 2. Evidencias de Base de Datos (Modelo Relacional 3NF)

- **Esquema DDL Normalizado (3NF):** Respaldo adjunto en [`schema_referencia.sql`](schema_referencia.sql) (origen: `database/schema.sql`).
- **Tablas Principales:** `users` (credenciales privadas), `player_profiles` (perfil competitivo LFG y Karma), `player_ratings` (valoraciones 1 a 5 estrellas), `games`, `tournaments`, `tournament_teams`, `tournament_matches`, `chat_messages`.
- **Capa Repository (`src/com/playmatch/repositorio/GestorBaseDatos.java`):** Acceso a datos centralizado con `PreparedStatement` parametrizado anti-SQLi y pool de conexiones `HikariCP`.

![Esquema Relacional 3NF](code_schema_sql.png)

![Persistencia Segura en GestorBaseDatos](code_db.png)
