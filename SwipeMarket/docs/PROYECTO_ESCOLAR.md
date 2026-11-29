# Memoria Técnica del Proyecto Escolar — SwipeMarket

| Campo | Detalle |
|---|---|
| **Institución** | Universidad Politécnica de Chiapas (UP Chiapas) |
| **Programa Educativo** | Ingeniería en Software |
| **Asignatura** | Desarrollo de Aplicaciones Móviles |
| **Grado y Grupo** | 4.º Cuatrimestre · Grupo C |
| **Integrantes** | Rey Emiliano Romero Suárez (`253439`) · Jahaziel Valencia Díaz (`253451`) |
| **Aplicación** | SwipeMarket — Marketplace local con descubrimiento por Swipe y trato directo |
| **Plataforma Cliente** | Android nativo (Kotlin 2.2 · Jetpack Compose · Material 3 · MVVM · Room · WorkManager) |
| **Plataforma Nube** | Node.js + Express REST API en Vercel Serverless + PostgreSQL en Neon |
| **Dispositivo de Pruebas** | Motorola moto g53 5G (`penang_g`, resolución `720×1600`, Android físico vía ADB) |

---

## 1. Resumen ejecutivo

**SwipeMarket** resuelve la dificultad de descubrir y contactar vendedores locales de confianza en Chiapas y México para tres rubros cotidianos (**Ropa**, **Trastes** y **Comida casera**) sin intermediarios ni comisiones. A diferencia de grupos informales en redes sociales donde no existe validación de identidad ni historial de acuerdos, la aplicación introduce:

1. **Validación manual de vendedores** mediante revisión de identificación oficial por parte de un Administrador.
2. **Descubrimiento dual** (catálogo filtrable + tarjetas tipo Swipe con aprendizaje explicable).
3. **Trato directo transparente** dentro del chat interno con confirmación bilateral y reseñas mutuas.
4. **Arquitectura híbrida Offline-First**, capaz de operar sin conexión guardando operaciones en **Room SQLite** y sincronizándolas automáticamente a **PostgreSQL en la nube** en cuanto se restablece internet.

---

## 2. Cobertura funcional por Sprint y Módulo (Sprints 1 al 9)

| Sprint | Módulo | Funcionalidades implementadas y verificadas |
|---|---|---|
| **Sprint 1** | Autenticación y sesión segura | Splash con verificación de sesión, Bienvenida, Registro (solo Cliente/Vendedor; Admin bloqueado), Login con validaciones y accesos demo, Recuperar contraseña, cifrado Tink AES-256 en `util/TokenStorage.kt` y rotación automática de tokens. |
| **Sprint 2** | Validación de vendedor | Formulario de solicitud (nombre comercial, teléfono privado, bio, tipo y fotos frente/reverso de INE/pasaporte), consulta de estado (`Pendiente`, `Vendedor validado`, `Rechazado` con motivo y reenvío). |
| **Sprint 3** | Catálogo del vendedor y moderación inicial | Mis productos con filtros de estado, publicación de artículos con 1–5 fotos y categoría fija, panel administrador con colas de vendedores y productos pendientes. |
| **Sprint 4** | Marketplace y detalle de producto | Cuadrícula de 2 columnas, búsqueda en tiempo real, filtros por las 3 categorías fijas, distancia aproximada Haversine y pantalla de detalle con cabecera parallax y botón *Contactar vendedor*. |
| **Sprint 5** | Modo Swipe, recomendaciones y favoritos | Selector de categoría, mazo deslizable con gestos y botones Like/Dislike, motor de puntaje `[-5, 20]` + bonos `+2/+1/+1` + exploración 1/5, pantalla de Favoritos y repaso de descartados sin perder preferencias. |
| **Sprint 6** | Chat interno y respuestas automáticas | Bandeja de conversaciones filtrable, chat en tiempo real con tarjeta del producto, aviso de privacidad sin teléfono expuesto, respuesta automática de bienvenida configurable por vendedor y envío offline con auto-sync. |
| **Sprint 7** | Tratos bilaterales y calificaciones | Creación de trato desde el chat, lista en proceso/confirmados, confirmación bilateral (*"Trato confirmado por ambas partes"*), cancelación y formulario de reseña con estrellas para usuario y producto. |
| **Sprint 8** | Perfil, reportes y moderación avanzada | Perfil propio con parallax, indicador en vivo de sincronización local/nube, edición de perfil y zona, perfil público de vendedor, hoja modal de reportes, bandeja de resolución de reportes y gestión/suspensión de cuentas. |
| **Sprint 9** | Integración nube, pruebas y documentación | Despliegue en producción (`https://swipemarket-api.vercel.app`), PostgreSQL en Neon, pruebas unitarias JUnit, pruebas E2E en moto g53 5G (online y offline), colección Postman e informe técnico. |

---

## 3. Modelo de datos (Nube PostgreSQL + Local Room SQLite)

### 3.1 Base de datos en la nube (PostgreSQL en Neon — 17 tablas)
1. `zones` (12 localidades con centroide `lat`/`lng` para Haversine sin GPS)
2. `categories` (3 filas inmutables: `ropa`, `trastes`, `comida`)
3. `users` (credenciales con hash `bcryptjs`, rol, zona y estado de suspensión)
4. `refresh_tokens` (tokens rotativos con hash SHA-256 y expiración)
5. `password_resets` (códigos temporales de recuperación)
6. `stored_files` (archivos binarios `BYTEA` con bandera `is_public` — serverless-safe en Vercel)
7. `seller_profiles` (perfil comercial, teléfono privado solo admin, IDs de INE y estado)
8. `products` (publicaciones con `client_local_id` para idempotencia offline)
9. `product_images` (galería ordenada vinculada a `/media/:id`)
10. `swipes` (historial `like`/`dislike` y bandera `revisited`)
11. `user_preferences` (puntajes `[-5, 20]` independientes de `swipes`)
12. `conversations` (hilo único comprador–vendedor–producto)
13. `messages` (mensajes con `is_auto_reply` y `client_local_id` único)
14. `auto_replies` (plantilla de respuesta automática por vendedor)
15. `deals` (tratos con banderas `buyer_confirmed` y `seller_confirmed`)
16. `reviews` (calificaciones 1–5 tras trato confirmado)
17. `reports` (reportes de moderación con resolución administrativa)

### 3.2 Base de datos local en Android (Room SQLite — 12 entidades)
`UserEntity`, `ZoneEntity`, `CategoryEntity`, `ProductEntity`, `SwipeEntity`, `UserPreferenceEntity`, `ConversationEntity`, `MessageEntity`, `AutoReplyEntity`, `DealEntity`, `SellerStatusEntity` y **`PendingSyncEntity`** (cola persistente de sincronización).

---

## 4. Contratos de la API REST en producción

URL base: **`https://swipemarket-api.vercel.app`**

| Grupo | Endpoints principales |
|---|---|
| Salud y catálogos | `GET /health`, `GET /zones`, `GET /categories`, `GET /media/:id` |
| Autenticación | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/me`, `PATCH /auth/me`, `POST /auth/recover-password`, `POST /auth/reset-password` |
| Vendedores | `POST /sellers/apply`, `GET /sellers/status`, `GET /sellers/products`, `GET /sellers/:id/public` |
| Productos y Swipe | `GET /products`, `GET /products/swipe`, `GET /products/:id`, `POST /products`, `PATCH /products/:id`, `POST /swipes`, `POST /swipes/revisit`, `GET /favorites`, `DELETE /favorites/:productId` |
| Chat y Tratos | `GET/POST /conversations`, `GET/POST /conversations/:id/messages`, `GET/PUT /auto-reply`, `GET/POST /deals`, `GET /deals/:id`, `PATCH /deals/:id/confirm`, `PATCH /deals/:id/cancel`, `POST /deals/:id/reviews`, `GET /users/:id/reviews`, `POST /reports` |
| Administrador (JWT `admin`) | `GET /admin/summary`, `GET/PATCH /admin/sellers`, `GET /admin/sellers/:id/documents/:side`, `GET/PATCH /admin/products`, `GET/PATCH /admin/reports`, `GET /admin/users`, `PATCH /admin/users/:id/status` |

---

## 5. Pruebas realizadas y resultados

### 5.1 Pruebas unitarias JUnit (`SwipeMarketUnitTest.kt`)
Ejecutadas con `.\gradlew.bat testDebugUnitTest`: **6 pruebas ejecutadas, 6 exitosas, 0 fallidas (0.12 s)**.

| Prueba | Verificación | Estado |
|---|---|---|
| `haversine_tuxtlaToSuchiapaDistanceIsRealistic` | Distancia Tuxtla Gutiérrez ↔ Suchiapa (~15.5 km) | PASÓ |
| `recommendation_clampsPointsBetweenMinus5And20` | Acotado estricto de preferencias en `[-5, 20]` | PASÓ |
| `recommendation_scoresBonusesAndExploration` | Bonos `+2/+1/+1` y regla exploratoria 1/5 | PASÓ |
| `formatters_mxnAndInitialsAndMediaUrl` | Formato `$MXN`, iniciales y resolución de URLs | PASÓ |
| `validators_emailAndPasswordRules` | Reglas de formato de correo y contraseña ≥ 8 caracteres | PASÓ |
| `apiErrorMapper_mapsNetworkAndTimeoutCleanly` | Mapeo limpio de errores de red y timeout | PASÓ |

### 5.2 Pruebas de integración en vivo (API Vercel + Neon PostgreSQL)
- **Conectividad:** `GET /health` → `200 OK` (`database: "connected"`).
- **Seguridad documental:** `GET /admin/sellers/:id/documents/front` → **`403 Forbidden`** con token de Cliente; **`200 OK` (`image/png`)** con token de Administrador.
- **Imágenes serverless:** `GET /media/:id` → `200 OK` (`image/png`) servida desde `stored_files`.
- **Corrección detectada durante pruebas:** En la primera pasada en vivo se identificó un error SQL en PostgreSQL (`column "points" is of type integer but expression is of type text` dentro de `GREATEST($5, LEAST($6, $4))` en `recommendationService.js`). Se agregó el casteo explícito `::int`, se redesplegó en Vercel y se confirmó `POST /swipes` en `201 Created`.

### 5.3 Pruebas End-to-End en dispositivo físico (Motorola moto g53 5G)
1. **Cliente:** Inicio de sesión con cuenta demo → carga de 9 productos reales con fotos desde la nube y distancias Haversine (`A 15.5 km`, `A 13 km`) → detalle de producto → Swipe categoría *Ropa* + *Me gusta* en *Guayabera de lino blanca talla M* (sincronizado a Neon) → listado de chat y conversación con *Taller Don Ramiro* mostrando la respuesta automática.
2. **Prueba crítica Offline-First (sin Wi-Fi → auto-sync):**
   - Se desactivó el Wi-Fi del moto g53 5G (`svc wifi disable`).
   - Dentro del chat se envió el mensaje `Hola_offline_Room_sync`. La app lo almacenó de inmediato en Room SQLite mostrando el banner *"Mensaje guardado localmente · se enviará al volver internet"* y la etiqueta ámbar *"Guardado local · esperando red"* (`docs/evidencias/09_modo_offline_pendiente.png`).
   - Se reactivó el Wi-Fi (`svc wifi enable`). Sin tocar ningún botón, `NetworkMonitor` disparó `SyncManager`, el mensaje subió automáticamente a Neon PostgreSQL con `client_local_id = 74bcf139-11aa-4c76-84f1-2cea20202ec0`, desapareció el indicador pendiente (`docs/evidencias/10_reconexion_autosync.png`) y en Perfil apareció `Conectado · Base local + nube activas · Pendientes por subir: 0` (`docs/evidencias/11_perfil_cliente.png`).
3. **Vendedor:** Revisión de catálogo propio (5 activos + 1 en revisión), formulario de publicación y pestaña *Tratos Confirmados* con botón *Calificar experiencia*.
4. **Administrador:** Dashboard con KPIs reales (`1 Vendedor`, `2 Productos`, `1 Reporte`), inspección privada de *Bordados Mariana Silva* con teléfono privado `9671122334` y fotos de identificación cargadas con JWT, bandeja de Reportes abiertos y Gestión de cuentas.
5. **Estabilidad:** Revisión de `adb logcat -d -s AndroidRuntime:E` al finalizar el recorrido completo → **0 excepciones fatales (`FATAL EXCEPTION`)**.

---

## 6. Conclusiones

La implementación integral de **SwipeMarket** demuestra la viabilidad técnica de combinar una arquitectura **MVVM estricta** (con 27 ViewModels dedicados, 1 por vista) junto con un esquema **Offline-First real** apoyado en Room SQLite, WorkManager y un backend serverless gratuito en Vercel + PostgreSQL en Neon. Separar claramente `model/`, `data/` (`local`, `remote`, `repository`, `sync`), `util/` (`TokenStorage` cifrado) y `viewmodel/` permitió detectar y resolver defectos en minutos durante las pruebas reales en el moto g53 5G, entregando una aplicación estable, segura y lista para demostración.
