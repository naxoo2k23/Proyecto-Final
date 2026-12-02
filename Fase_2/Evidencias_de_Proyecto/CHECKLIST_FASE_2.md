# Checklist de Cumplimiento · Fase 2 (Diseño, Desarrollo Base e Informe de Avance)

Registro de hitos técnicos y entregables cumplidos durante la **Fase 2** del proyecto **ENFA PLAY (PlayMatch)**:

## Arquitectura, Base de Datos y Seguridad
- [x] Implementación de arquitectura modular en 3 capas (Frontend PWA, Servidor Java 21 REST, Persistencia JDBC).
- [x] Diseño y normalización de base de datos relacional en Tercera Forma Normal (3NF · 22 tablas) compatible con PostgreSQL (HikariCP) y respaldo SQLite.
- [x] Seguridad criptográfica implementada en `SeguridadUtil.java` (`PBKDF2WithHmacSHA256` con sal aleatoria y tokens `HmacSHA256`).
- [x] Consultas parametrizadas (`PreparedStatement`) contra inyección SQL y sanitización XSS (`escapeHtml`).

## Módulos Funcionales Base
- [x] Registro, inicio de sesión, perfiles competitivos LFG y sistema de Karma / reseñas.
- [x] Catálogo dinámico de juegos, lobbies de escuadra, torneos con llaves y chat en tiempo real.

## Entregables y Evidencias
- [x] Informe de avance técnico Fase 2 (`INFORME_AVANCE_PROYECTO_APT_FASE_2.md` y `.docx`).
- [x] Presentación de avance Fase 2 (`PlayMatch_Presentacion_Fase_2.pptx`).
