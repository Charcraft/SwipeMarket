# Guía de Estudio y Defensa Técnica — SwipeMarket (`v26.1.0`)

> **Proyecto:** SwipeMarket — Marketplace local con descubrimiento tipo Swipe y trato directo  
> **Institución:** Universidad Politécnica de Chiapas · Ingeniería en Software · Grupo 4C  
> **Asignatura:** Desarrollo de Aplicaciones Móviles  
> **Autores:** Rey Emiliano Romero Suárez (`253439`) · Jahaziel Valencia Díaz (`253451`)  
> **Versión:** `v26.1.0` (`año.cambios_primarios.cambios_secundarios`)

Esta guía está diseñada para comprender y explicar **cada capa, archivo, tabla, endpoint, dependencia y decisión técnica** del proyecto SwipeMarket de principio a fin.

---

## Índice

1. [Visión general, roles y reglas de negocio](#1-visión-general-roles-y-reglas-de-negocio)
2. [Esquema de versionado (`v26.1.0`)](#2-esquema-de-versionado-v2610)
3. [Estructura completa del repositorio](#3-estructura-completa-del-repositorio)
4. [Arquitectura Android (MVVM estricto) y mapa de los 27 ViewModels](#4-arquitectura-android-mvvm-estricto-y-mapa-de-los-27-viewmodels)
5. [Bases de datos: Persistencia híbrida Offline-First (Room + PostgreSQL)](#5-bases-de-datos-persistencia-híbrida-offline-first-room--postgresql)
6. [Motor de recomendación por afinidad y cercanía Haversine (sin GPS)](#6-motor-de-recomendación-por-afinidad-y-cercanía-haversine-sin-gps)
7. [API REST (`swipemarket-api`): arquitectura y catálogo de endpoints](#7-api-rest-swipemarket-api-arquitectura-y-catálogo-de-endpoints)
8. [Seguridad, autenticación JWT y privacidad de datos](#8-seguridad-autenticación-jwt-y-privacidad-de-datos)
9. [Diseño UI/UX, Accesibilidad (WCAG 2.2 AA), Animaciones y Responsive](#9-diseño-uiux-accesibilidad-wcag-22-aa-animaciones-y-responsive)
10. [Dependencias de Android y del Backend (qué hace cada una)](#10-dependencias-de-android-y-del-backend-qué-hace-cada-una)
11. [Pruebas unitarias, colección Postman y verificación en dispositivo físico](#11-pruebas-unitarias-colección-postman-y-verificación-en-dispositivo-físico)
12. [Cómo compilar, ejecutar en local y desplegar](#12-cómo-compilar-ejecutar-en-local-y-desplegar)
13. [Banco de preguntas frecuentes para exposición (Q&A)](#13-banco-de-preguntas-frecuentes-para-exposición-qa)

---

## 1. Visión general, roles y reglas de negocio

SwipeMarket es un sistema completo formado por:
1. Una **aplicación móvil Android nativa** (`SwipeMarket/`) escrita en **Kotlin + Jetpack Compose + Material 3**.
2. Una **API REST en producción** (`swipemarket-api/`) escrita en **Node.js + Express**, desplegada en **Vercel Serverless** (`https://swipemarket-api.vercel.app`) y conectada a **PostgreSQL administrado en Neon**.

### Reglas de negocio fundamentales (qué hace y qué NO hace)
- **3 categorías fijas:** `Ropa` (`ropa`), `Trastes` (`trastes`) y `Comida casera` (`comida`). No se crean categorías arbitrarias para mantener orden y claridad.
- **Trato directo persona a persona:** la aplicación **no procesa pagos, no tiene carrito ni cobra comisiones**. El precio publicado es de referencia; comprador y vendedor acuerdan entrega y pago por el chat interno y luego confirman el trato en **2 pasos** (confirmación bilateral).
- **Sin GPS ni rastreo en tiempo real:** el usuario selecciona una **zona/localidad** (12 zonas precargadas de Chiapas/México con su latitud y longitud central). La cercanía se calcula entre centroides de zona mediante la **fórmula de Haversine**.
- **Privacidad estricta:**
  - El teléfono del vendedor y las fotografías de su identificación oficial (**INE / Pasaporte**) son **estrictamente privadas**: solo el **Administrador** puede verlas en su pantalla de validación.
  - Si un cliente o vendedor intenta solicitar un documento de identidad por API (`/admin/sellers/:id/documents/:side`), el servidor responde **`403 Forbidden`**.
- **3 roles diferenciados (cada uno con su barra inferior de 4 pestañas en `RoleBottomBar.kt`):**
  - **Cliente (`client`):** `Swipe`, `Marketplace`, `Chat`, `Perfil`.
  - **Vendedor (`seller`):** `Catálogo`, `Mensajes`, `Tratos`, `Perfil` (más publicación de artículos, respuesta automática y validación de identidad).
  - **Administrador (`admin`):** `Pendientes` (KPIs + validación de vendedores y productos), `Reportes`, `Cuentas`, `Ajustes` (Perfil).

---

## 2. Esquema de versionado (`v26.1.0`)

El proyecto adopta un versionado calendario-funcional con el formato **`vAA.PRIMARIO.SECUNDARIO`**:

```text
v  26  .  1  .  0
   │      │     └── Cambios secundarios (corrección de bugs, pulido visual, optimizaciones)
   │      └──────── Cambios primarios (nuevos módulos, arquitectura, cambios mayores de API)
   └─────────────── Año calendario en 2 dígitos (26 = 2026)
```

### ¿Cómo evoluciona el número de versión?
- **`v26.1.0`** → Primera liberación funcional completa del año 2026 (estado actual).
- **`v26.1.1`** → Si se corrige un bug puntual o se mejora un texto/estilo sin agregar módulos nuevos (cambio secundario).
- **`v26.2.0`** → Si se agrega un módulo completo nuevo (por ejemplo, notificaciones push o búsqueda por voz) durante 2026 (cambio primario; el secundario vuelve a `0`).
- **`v27.1.0`** → Primera versión primaria liberada en el año 2027.

### ¿Dónde está declarado el versionado dentro del código?
| Componente | Archivo exacto | Valor configurado |
|---|---|---|
| **App Android (Gradle)** | `SwipeMarket/app/build.gradle.kts` | `versionName = "26.1.0"` y `versionCode = 260100` (`AA` + `PP` + `SS` entero incremental para Android) |
| **API REST (Node.js)** | `swipemarket-api/package.json` y `package-lock.json` | `"version": "26.1.0"` |
| **Respuestas del servidor** | `swipemarket-api/src/app.js` (`GET /` y `GET /health`) | `"version": "26.1.0"` |
| **Control de versiones** | Tag anotado en Git + GitHub Releases + `CHANGELOG.md` | `v26.1.0` con entregable `SwipeMarket-v26.1.0.apk` |

---

## 3. Estructura completa del repositorio

```text
SwipeMarket/                              # Raíz del repositorio
├── README.md                             # Portada, diagrama, cuentas demo y cómo probar
├── GUIA_DE_ESTUDIO.md                    # Esta guía detallada de estudio y explicación
├── CHANGELOG.md                          # Registro formal de versiones (v26.1.0)
├── .gitignore                            # Protege secretos (.env, keystores) y carpetas generadas
├── docs/
│   ├── SwipeMarket_Informe_Tecnico.pdf   # Informe académico-técnico final (11 páginas)
│   └── SwipeMarket_Informe_Tecnico.docx  # Versión editable del informe
│
├── SwipeMarket/                          # MÓDULO 1: APLICACIÓN ANDROID (KOTLIN + COMPOSE)
│   ├── build.gradle.kts                  # Plugins globales del proyecto Gradle
│   ├── settings.gradle.kts               # Configuración del módulo :app
│   ├── gradle/libs.versions.toml         # Catálogo centralizado de versiones y librerías
│   ├── docs/                             # Documentación MVVM + 18 capturas de dispositivo físico
│   └── app/
│       ├── build.gradle.kts              # Config Android (minSdk 24, targetSdk 35, version 26.1.0, API_BASE_URL)
│       └── src/
│           ├── main/
│           │   ├── AndroidManifest.xml   # Permisos (INTERNET, ACCESS_NETWORK_STATE) y MainActivity
│           │   ├── res/                  # Íconos adaptativos, mipmaps, logotipo, strings y temas XML
│           │   └── java/com/upchiapas/swipemarket/
│           │       ├── SwipeMarketApp.kt # Clase Application + AppContainer (DI manual) + caché Coil
│           │       ├── MainActivity.kt   # Activity única con edge-to-edge + SwipeMarketTheme
│           │       ├── model/            # 5 archivos de modelos de dominio puros (Kotlin data classes)
│           │       ├── data/
│           │       │   ├── local/        # Base local Room SQLite (Entities, Daos, SwipeMarketDatabase)
│           │       │   ├── remote/       # Retrofit (SwipeMarketApi, RemoteDtos, RetrofitClient)
│           │       │   ├── repository/   # 8 repositorios que coordinan Room + API REST + SyncManager
│           │       │   └── sync/         # SyncManager + SyncWorker (WorkManager offline-first)
│           │       ├── util/             # TokenStorage (Tink), NetworkMonitor, DomainUtils
│           │       ├── viewmodel/        # 27 ViewModels dedicados (1 por vista) + AppViewModelExt
│           │       ├── navigation/       # AppNavGraph.kt (rutas tipadas para los 3 roles)
│           │       └── ui/
│           │           ├── theme/        # Color.kt, Type.kt, Theme.kt (paleta oficial Figma)
│           │           ├── components/   # BrandLogo, DesignComponents, ProductAndState, RoleBottomBar
│           │           └── views/        # 13 archivos con las pantallas Compose agrupadas por dominio
│           └── test/java/com/upchiapas/swipemarket/
│               └── SwipeMarketUnitTest.kt # 6 pruebas unitarias JUnit 4
│
└── swipemarket-api/                      # MÓDULO 2: API REST (NODE.JS + EXPRESS + POSTGRESQL)
    ├── package.json                      # Scripts y dependencias (version 26.1.0)
    ├── vercel.json                       # Enrutamiento Serverless hacia api/index.js
    ├── .env.example                      # Plantilla de variables de entorno (sin credenciales reales)
    ├── api/index.js                      # Handler Serverless exportado para Vercel
    ├── postman/                          # Colección Postman lista para probar los endpoints
    └── src/
        ├── index.js                      # Servidor HTTP local (npm start / npm run dev)
        ├── app.js                        # Instancia Express, CORS, JSON 12MB, /health y manejo 404
        ├── routes/index.js               # Definición de los 38 endpoints REST y middlewares
        ├── middleware/
        │   ├── auth.js                   # Verificación JWT (requireAuth, optionalAuth, requireRole)
        │   └── errorHandler.js           # Manejo unificado de errores JSON
        ├── controllers/                  # 8 controladores con la lógica de cada recurso
        ├── services/                     # recommendationService, storageService, tokenService, emailService
        └── db/
            ├── index.js                  # Pool de conexiones PostgreSQL (pg) con SSL
            ├── schema.sql                # DDL completo de las 17 tablas + índices + constraints
            └── bootstrap.js              # Migración + siembra idempotente de datos iniciales
```

---

## 4. Arquitectura Android (MVVM estricto) y mapa de los 27 ViewModels

### ¿Por qué MVVM y cómo fluyen los datos?
El cliente Android implementa **Model–View–ViewModel (MVVM)** con flujo de datos unidireccional (**UDF**):

```mermaid
flowchart TD
    V["Vista Compose (ui/views/*.kt)\nRenderiza estado inmutable y emite eventos de usuario"]
    VM["ViewModel dedicado (viewmodel/*ViewModel.kt)\nExpone StateFlow<UiState> y lanza corrutinas viewModelScope"]
    R["Repositorio (data/repository/*.kt)\nDecide si leer de Room (local) o API REST (nube)"]
    L[("Room SQLite\nFuente inmediata / offline")]
    N["Retrofit + OkHttp\nAPI REST PostgreSQL"]

    V -->|"Acciones del usuario (clics, texto, swipe)"| VM
    VM -->|"StateFlow<UiState> (collectAsStateWithLifecycle)"| V
    VM --> R
    R <--> L
    R <--> N
```

- **Ninguna Vista (`@Composable`)** hace llamadas HTTP ni consultas SQL directas.
- **Cada Vista tiene su propio archivo `*ViewModel.kt`** dentro de `viewmodel/`, cumpliendo estrictamente el principio de responsabilidad única.
- **Inyección de dependencias manual (`SwipeMarketApp.kt` → `AppContainer`):**
  - Al iniciar la app, `SwipeMarketApp.onCreate()` instancia `AppContainer`, que crea una sola instancia compartida (*singleton*) de `TokenStorage`, `NetworkMonitor`, `SwipeMarketDatabase`, `RetrofitClient`, `SyncManager` y los 9 repositorios (`Auth`, `Catalog`, `Product`, `Swipe`, `Chat`, `Deal`, `Seller`, `Report`, `Admin`).
  - Las pantallas obtienen su ViewModel usando la función auxiliar `appViewModel { container -> ... }` definida en `viewmodel/AppViewModelExt.kt`, evitando sobrecarga innecesaria de frameworks pesados y facilitando el mantenimiento.

### Mapa completo de los 27 ViewModels dedicados y sus Vistas

| # | ViewModel (`viewmodel/`) | Archivo de Vista (`ui/views/`) | Rol / Módulo | Responsabilidad principal |
|---|---|---|---|---|
| 1 | `SplashViewModel.kt` | `auth/SplashScreen.kt` | General | Verifica sesión cifrada en `TokenStorage`, sincroniza catálogos base y decide ruta inicial (`welcome` o home del rol). |
| 2 | `WelcomeViewModel.kt` | `auth/WelcomeScreen.kt` | Público | Carga productos destacados para las tarjetas visuales de bienvenida. |
| 3 | `LoginViewModel.kt` | `auth/LoginScreen.kt` | Público | Valida correo/contraseña, ejecuta `POST /auth/login`, guarda sesión cifrada e incluye accesos rápidos demo. |
| 4 | `RegisterViewModel.kt` | `auth/RegisterScreen.kt` | Público | Flujo paso a paso (rol Cliente/Vendedor, datos, selección de zona en Chiapas) y registro en nube. |
| 5 | `RecoverPasswordViewModel.kt` | `auth/RecoverPasswordScreen.kt` | Público | Solicita código OTP (`POST /auth/recover-password`) y restablece contraseña (`POST /auth/reset-password`). |
| 6 | `MarketplaceViewModel.kt` | `feed/MarketplaceScreen.kt` | Cliente | Observa productos en Room + actualiza desde nube, gestiona búsqueda, chips de categoría, hoja de filtros/ordenamiento y favoritos. |
| 7 | `SwipeCategoryViewModel.kt` | `swipe/SwipeScreens.kt` | Cliente | Lista las 3 categorías fijas (`Ropa`, `Trastes`, `Comida casera`) con conteo de artículos y opción "Ver todo". |
| 8 | `SwipeDeckViewModel.kt` | `swipe/SwipeScreens.kt` | Cliente | Carga mazo ordenado por afinidad, registra `like`/`dislike` (funciona offline en Room) y permite revisitar descartados. |
| 9 | `FavoritesViewModel.kt` | `swipe/SwipeScreens.kt` | Cliente | Muestra los artículos guardados con "Me gusta" y permite quitar favoritos o abrir su detalle. |
| 10 | `ProductDetailViewModel.kt` | `detail/ProductDetailScreen.kt` | Cliente/Vendedor | Carga detalle completo del artículo, alterna favorito, abre o crea conversación con el vendedor y enlaza reportes. |
| 11 | `ReportViewModel.kt` | `detail/ProductDetailScreen.kt` | Cliente/Vendedor | Hoja modal para reportar un producto o usuario con motivo y detalles (soporta cola offline). |
| 12 | `ConversationsViewModel.kt` | `chat/ChatScreens.kt` | Cliente/Vendedor | Lista bandeja de conversaciones activas con último mensaje, producto asociado y estado del trato. |
| 13 | `ChatViewModel.kt` | `chat/ChatScreens.kt` | Cliente/Vendedor | Observa mensajes en tiempo real desde Room, envía mensajes online u offline (auto-sync), respuestas rápidas e inicia tratos. |
| 14 | `AutoReplyViewModel.kt` | `seller/SellerScreens.kt` | Vendedor | Activa/edita el mensaje de respuesta automática que se envía al abrir una conversación nueva. |
| 15 | `DealsViewModel.kt` | `deal/DealScreens.kt` | Cliente/Vendedor | Lista tratos separados en pestañas `En proceso` y `Confirmados`. |
| 16 | `DealDetailViewModel.kt` | `deal/DealScreens.kt` | Cliente/Vendedor | Muestra confirmación bilateral en 2 pasos (comprador + vendedor), permite confirmar o cancelar trato. |
| 17 | `ReviewViewModel.kt` | `deal/DealScreens.kt` | Cliente/Vendedor | Califica a la contraparte (1–5 estrellas), al producto, selecciona etiquetas rápidas y envía comentario único por trato. |
| 18 | `ProfileViewModel.kt` | `profile/ProfileScreens.kt` | Todos | Carga perfil en paralelo (`coroutineScope { async }`), favoritos, historial, reseñas, edición de nombre/zona, estado de sync y logout. |
| 19 | `PublicSellerProfileViewModel.kt` | `profile/ProfileScreens.kt` | Cliente | Perfil público de un vendedor (insignia `"Vendedor validado"`, calificación promedio, catálogo activo y reseñas; sin teléfono). |
| 20 | `SellerValidationViewModel.kt` | `seller/SellerScreens.kt` | Vendedor | Envía solicitud de vendedor con nombre comercial, teléfono, tipo de documento (`INE`/`PASAPORTE`) y fotos frente/reverso comprimidas. |
| 21 | `SellerCatalogViewModel.kt` | `seller/SellerScreens.kt` | Vendedor | Muestra publicaciones propias filtrables por estado (`Todos`, `Activos`, `En revisión`, `Rechazados`) y motivo de rechazo. |
| 22 | `PublishProductViewModel.kt` | `seller/SellerScreens.kt` | Vendedor | Formulario en 2 tarjetas para publicar producto con hasta 5 fotos (guarda local en Room si no hay red y sube al reconectar). |
| 23 | `AdminDashboardViewModel.kt` | `admin/AdminScreens.kt` | Admin | Carga KPIs y listas de vendedores/productos pendientes en paralelo; permite navegar entre pestañas y a Reportes desde los KPIs. |
| 24 | `AdminSellerReviewViewModel.kt` | `admin/AdminScreens.kt` | Admin | Consulta teléfono privado y fotos INE frente/reverso autenticadas con Coil/OkHttp; aprueba o rechaza con motivo. |
| 25 | `AdminProductReviewViewModel.kt` | `admin/AdminScreens.kt` | Admin | Revisa fotos, precio y descripción de publicaciones pendientes para aprobarlas (visibles en Marketplace) o rechazarlas. |
| 26 | `AdminReportsViewModel.kt` | `admin/AdminScreens.kt` | Admin | Bandeja de incidencias (`Abiertos`, `Resueltos`, `Todos`) con hoja de resolución, descarte o suspensión de cuenta. |
| 27 | `AdminUsersViewModel.kt` | `admin/AdminScreens.kt` | Admin | Directorio de cuentas con buscador, filtro por rol/suspendidos y acción `Suspender` / `Reactivar`. |

### Navegación centralizada (`navigation/AppNavGraph.kt`)
- Gestiona las **24 rutas tipadas** de Compose Navigation en un único `NavHost` con transiciones suaves (`fadeIn`/`fadeOut`).
- Observa el flujo `retrofitClient.sessionExpired`: si el *refresh token* caduca o es revocado, redirige automáticamente a `login?expired=true` limpiando la pila (`popUpTo(0)`).
- Preserva estado al cambiar de pestaña en la barra inferior (`saveState = true`, `restoreState = true`, `launchSingleTop = true`).

---

## 5. Bases de datos: Persistencia híbrida Offline-First (Room + PostgreSQL)

SwipeMarket **no depende 100% de tener internet en todo momento**. Combina una base de datos local en el dispositivo con una base de datos relacional en la nube sincronizadas automáticamente.

### 5.1 Base de datos local — Room SQLite (`SwipeMarket/app/.../data/local/`)
Definida en `SwipeMarketDatabase.kt` (versión 1), `Entities.kt` y `Daos.kt`, contiene **12 tablas SQLite**:

| # | Tabla Room (`@Entity`) | Clase Kotlin | Para qué se utiliza localmente |
|---|---|---|---|
| 1 | `user_profile` | `UserProfileEntity` | Datos del usuario autenticado, conteos y reputación disponibles sin red. |
| 2 | `zones` | `ZoneEntity` | Catálogo de 12 localidades con coordenadas para registros y filtros offline. |
| 3 | `categories` | `CategoryEntity` | Las 3 categorías fijas y sus contadores. |
| 4 | `products` | `ProductEntity` | Caché del Marketplace, favoritos y borradores locales (`id = "local:<uuid>"`) pendientes de subir. |
| 5 | `swipes` | `SwipeEntity` | Registro local de `like`/`dislike` y su estado de sincronización (`PENDING`/`SYNCED`). |
| 6 | `user_preferences` | `UserPreferenceEntity` | Puntajes locales por categoría y etiqueta para ordenar recomendaciones incluso sin conexión. |
| 7 | `conversations` | `ConversationEntity` | Lista de chats disponibles en lectura inmediata. |
| 8 | `messages` | `MessageEntity` | Mensajes del servidor (`srv:<id>`) y mensajes redactados offline (`loc:<uuid>`). |
| 9 | `deals` | `DealEntity` | Tratos en proceso y confirmados. |
| 10 | `auto_reply` | `AutoReplyEntity` | Configuración de respuesta automática del vendedor. |
| 11 | `search_history` | `SearchHistoryEntity` | Historial reciente de búsquedas en el dispositivo. |
| 12 | `pending_sync_queue` | `PendingSyncEntity` | **Cola persistente de sincronización (Outbox)**: guarda cada acción ejecutada sin internet en formato JSON (`actionType`, `payloadJson`, `retries`). |

### 5.2 ¿Cómo funciona el motor de sincronización Offline-First? (`data/sync/`)
Archivos clave: `NetworkMonitor.kt`, `SyncManager.kt` y `SyncWorker.kt`.

1. **Cuando el usuario realiza una acción sin conexión** (ej. envía un mensaje en el chat, da `Like` en Swipe, publica un producto, confirma un trato, califica o reporta):
   - El Repositorio guarda el cambio **inmediatamente en Room SQLite** con `syncStatus = PENDING` y un `clientLocalId` único (UUID).
   - La UI se actualiza al instante (porque observa Room vía `Flow`) y muestra la etiqueta `"Guardado local · esperando red"` y el banner superior de operaciones pendientes.
   - Se inserta la tarea en `pending_sync_queue` y se agenda un `OneTimeWorkRequest` en **WorkManager** con restricción `NetworkType.CONNECTED`.
2. **Cuando regresa el Wi-Fi o los datos móviles:**
   - `NetworkMonitor` detecta la conexión en tiempo real vía `ConnectivityManager.NetworkCallback` y dispara `syncManager.syncPendingNow()` (además de `SyncWorker` periódico de respaldo con WorkManager).
   - `SyncManager` usa un `Mutex` para procesar la cola en orden sin condiciones de carrera, enviando cada operación a la API REST (`SWIPE`, `SEND_MESSAGE`, `CREATE_PRODUCT`, `CONFIRM_DEAL`, `CREATE_REVIEW`, `CREATE_REPORT`, `SAVE_AUTO_REPLY`).
   - **Prevención de duplicados (Idempotencia):** las tablas `messages`, `products` y `reports` en PostgreSQL tienen restricción **`client_local_id TEXT UNIQUE`**. Si una petición se reintenta por un corte intermitente, el servidor detecta el `client_local_id` y no crea registros repetidos.
   - Al recibir confirmación del servidor, Room reemplaza el registro temporal (`loc:<uuid>`) por el registro oficial (`srv:<id>`) con `SYNCED`, borra la tarea de `pending_sync_queue` y el contador baja a **`Pendientes por subir: 0`**.

### 5.3 Base de datos en la nube — PostgreSQL en Neon (`swipemarket-api/src/db/schema.sql`)
Contiene **17 tablas relacionales** con llaves foráneas (`ON DELETE CASCADE` / `SET NULL`), restricciones `CHECK` e índices de rendimiento:

```mermaid
erDiagram
    zones ||--o{ users : "pertenece a"
    users ||--o{ refresh_tokens : "sesiones"
    users ||--o{ password_resets : "OTPs"
    users ||--o| seller_profiles : "validación"
    users ||--o| auto_replies : "configura"
    users ||--o{ stored_files : "sube"
    stored_files ||--o{ seller_profiles : "INE frente/reverso"
    users ||--o{ products : "publica"
    categories ||--o{ products : "clasifica"
    products ||--o{ product_images : "galería"
    stored_files ||--o{ product_images : "binario"
    users ||--o{ swipes : "interactúa"
    products ||--o{ swipes : "recibe"
    users ||--o{ user_preferences : "afinidad"
    products ||--o{ conversations : "origina"
    conversations ||--o{ messages : "contiene"
    conversations ||--o| deals : "formaliza"
    deals ||--o{ reviews : "califica"
    users ||--o{ reports : "reporta"
```

| Grupo | Tablas PostgreSQL (17 en total) | Detalle técnico clave |
|---|---|---|
| **Catálogos** | `zones`, `categories` | 12 zonas con `(lat, lng)` y 3 categorías fijas (`ropa`, `trastes`, `comida`). |
| **Identidad y Acceso** | `users`, `refresh_tokens`, `password_resets` | UUIDs generados con `pgcrypto`, roles restringidos (`client`/`seller`/`admin`), hash de contraseña bcrypt, refresh token almacenado como hash SHA-256. |
| **Multimedia** | `stored_files`, `product_images` | Binarios (`BYTEA`) con `scope IN ('product', 'id_doc')`. Permite desplegar en Vercel Serverless sin disco efímero ni costos externos de S3. |
| **Vendedores y Productos** | `seller_profiles`, `products` | Estados estrictos (`pending`, `approved`, `rejected`), motivo de rechazo, `tags TEXT[]`, `client_local_id UNIQUE`. |
| **Descubrimiento Swipe** | `swipes`, `user_preferences` | `UNIQUE(user_id, product_id)` en swipes; `points BETWEEN -5 AND 20` en preferencias. |
| **Mensajería** | `conversations`, `messages`, `auto_replies` | Una conversación única por `(product_id, buyer_id, seller_id)`, indicador `is_auto_reply`, `client_local_id UNIQUE`. |
| **Tratos y Moderación** | `deals`, `reviews`, `reports` | Confirmación bilateral (`buyer_confirmed`, `seller_confirmed`), máximo 1 reseña por autor y trato (`UNIQUE(deal_id, author_id)`), reportes tipados (`user`/`product`). |

---

## 6. Motor de recomendación por afinidad y cercanía Haversine (sin GPS)

Implementado de forma simétrica tanto en el servidor (`swipemarket-api/src/services/recommendationService.js`) como en Android (`SwipeMarket/.../util/DomainUtils.kt` para funcionamiento offline y pruebas unitarias):

### Fórmula de cercanía Haversine
Calcula la distancia en kilómetros entre el centroide `(lat1, lng1)` de la zona del comprador y `(lat2, lng2)` de la zona del vendedor usando el radio terrestre $R = 6371\text{ km}$, sin solicitar permiso de ubicación GPS ni rastrear al usuario.

### Motor de recomendación explicable por puntos
Cada acción del usuario ajusta el puntaje de la **categoría** y de cada **etiqueta (`tag`)** del producto en `user_preferences`, siempre acotado al rango **`[-5, +20]`**:

| Acción del usuario | Delta de puntos |
|---|---|
| Swipe derecha (**Me gusta / Like**) | **`+2`** |
| Swipe izquierda (**Descartar / Dislike**) | **`-1`** |
| **Iniciar conversación** por un producto | **`+3`** |
| **Confirmar trato** exitosamente | **`+5`** |

Al ordenar el mazo de Swipe o el Marketplace en modo *Recomendados*, cada producto suma:
$$\text{Score} = \text{PuntosCategoría} + \sum \text{PuntosEtiquetas} + \text{BonoZona}(+2) + \text{BonoReciente48h}(+1) + \text{BonoVendedor}\ge 4.5\bigstar (+1)$$

**Regla de exploración anti-burbuja:** en el mazo de Swipe, **1 de cada 5 tarjetas** se intercala automáticamente desde la categoría con menor puntaje para evitar que el usuario quede atrapado viendo siempre un solo tipo de artículo.

---

## 7. API REST (`swipemarket-api`): arquitectura y catálogo de endpoints

### Flujo de una petición HTTP en el backend
```text
Cliente Android (HTTPS + Bearer JWT)
   │
   ▼
api/index.js (Vercel Serverless) o src/index.js (local)
   │
   ▼
src/app.js (CORS, express.json 12MB, /health, montaje / y /api)
   │
   ▼
src/routes/index.js (Multer en memoria + requireAuth / requireRole)
   │
   ▼
src/controllers/*.js (Validación, orquestación y respuesta JSON estándar)
   │
   ▼
src/services/*.js + src/db/index.js (Consultas parametrizadas $1,$2 a PostgreSQL Neon)
```
Todas las respuestas siguen el formato unificado `{ "success": true, "data": ... }` o `{ "success": false, "code": "...", "message": "..." }` gestionado por `src/middleware/errorHandler.js`.

### Catálogo completo de endpoints (`src/routes/index.js`)

| Módulo | Método y Ruta | Protección | Descripción |
|---|---|---|---|
| **Salud y Catálogos** | `GET /health` | Pública | Verifica conexión viva con PostgreSQL y reporta versión `26.1.0`. |
| | `GET /categories` | Pública | Lista las 3 categorías fijas y conteo de productos aprobados. |
| | `GET /zones` | Pública | Lista las 12 localidades con coordenadas. |
| | `GET /media/:id` | Pública | Sirve imágenes públicas de productos (`scope='product'`) con header `Cache-Control: public, max-age=604800, immutable`. |
| **Autenticación** | `POST /auth/register` | Pública | Registra cuenta (`client` o `seller`) con hash bcrypt y emite tokens. |
| | `POST /auth/login` | Pública | Autentica credenciales y devuelve `accessToken` + `refreshToken` + perfil. |
| | `POST /auth/refresh` | Pública | Rota y renueva tokens validando el hash SHA-256 en `refresh_tokens`. |
| | `POST /auth/logout` | JWT | Revoca el refresh token de la sesión actual. |
| | `GET /auth/me` · `PATCH /auth/me` | JWT | Consulta o actualiza nombre y zona del usuario autenticado. |
| | `POST /auth/recover-password` · `/reset-password` | Pública | Genera OTP temporal (15 min) y actualiza contraseña. |
| **Vendedores** | `POST /sellers/apply` | JWT | Envía solicitud de vendedor con teléfono e INE frente/reverso (multipart o base64). |
| | `GET /sellers/status` | JWT | Consulta estado de validación (`pending`, `approved`, `rejected`). |
| | `GET /sellers/products` | JWT | Lista el catálogo propio del vendedor con todos los estados. |
| | `GET /sellers/:id/public` | Opcional | Perfil público de un vendedor (nunca expone teléfono ni INE). |
| **Productos** | `GET /products` | Opcional | Feed Marketplace con filtros (`category`, `q`, `minPrice`, `maxPrice`, `sort`). |
| | `GET /products/swipe` | JWT | Mazo de tarjetas no evaluadas ordenadas por `recommendationService`. |
| | `GET /products/:id` | Opcional | Detalle completo del producto, imágenes y resumen del vendedor. |
| | `POST /products` · `PATCH /products/:id` | JWT | Publica (pasa a estado `pending`) o edita artículo de vendedor validado. |
| **Swipe y Favoritos** | `POST /swipes` | JWT | Registra `like`/`dislike` y aplica delta de afinidad en `user_preferences`. |
| | `POST /swipes/revisit` | JWT | Marca descartados para volver a mostrarlos en el mazo. |
| | `GET /favorites` · `DELETE /favorites/:productId` | JWT | Lista o elimina artículos marcados con "Me gusta". |
| **Chat** | `GET /conversations` · `POST /conversations` | JWT | Lista o crea conversación única por producto (dispara auto-respuesta si el vendedor la activó). |
| | `GET /conversations/:id/messages` · `POST .../messages` | JWT | Obtiene historial o envía mensaje (idempotente con `client_local_id`). |
| | `GET /auto-reply` · `PUT /auto-reply` | JWT | Consulta o guarda el mensaje automático del vendedor. |
| **Tratos y Reseñas** | `GET /deals` · `GET /deals/:id` · `POST /deals` | JWT | Lista, consulta o inicia un trato dentro de una conversación. |
| | `PATCH /deals/:id/confirm` · `/cancel` | JWT | Confirma la parte del usuario (al confirmar ambos cambia a `confirmed`) o cancela. |
| | `POST /deals/:id/reviews` · `GET /users/:id/reviews` | JWT / Opc. | Envía calificación única por trato y consulta reputación pública. |
| | `POST /reports` | JWT | Registra un reporte contra producto o usuario. |
| **Administración** | `GET /admin/summary` | JWT + `admin` | Contadores KPI de vendedores pendientes, productos pendientes y reportes abiertos. |
| | `GET /admin/sellers` · `PATCH /admin/sellers/:id` | JWT + `admin` | Lista solicitudes y aprueba/rechaza vendedores. |
| | `GET /admin/sellers/:id/documents/:side` | JWT + `admin` | Sirve imagen binaria privada de INE (`front`/`back`); devuelve `403` a cualquier otro rol. |
| | `GET /admin/products` · `PATCH /admin/products/:id` | JWT + `admin` | Modera publicaciones pendientes (aprobar o rechazar con motivo). |
| | `GET /admin/reports` · `PATCH /admin/reports/:id` | JWT + `admin` | Revisa incidencias y permite resolver, descartar o suspender cuentas. |
| | `GET /admin/users` · `PATCH /admin/users/:id/status` | JWT + `admin` | Directorio global de usuarios con suspensión/reactivación inmediata. |

---

## 8. Seguridad, autenticación JWT y privacidad de datos

1. **Contraseñas:** nunca se guardan en texto plano; se encriptan con **`bcryptjs`** (salt automático).
2. **Tokens de doble capa (`src/services/tokenService.js`):**
   - **Access Token (JWT):** vida corta (30 minutos), firmado con `JWT_SECRET`, viaja en el encabezado `Authorization: Bearer <token>`.
   - **Refresh Token:** vida de 30 días, almacenado en PostgreSQL únicamente como **hash SHA-256** (`refresh_tokens`), con revocación en logout y rotación en cada renovación.
3. **Cifrado en Android (`util/TokenStorage.kt`):**
   - Los tokens se cifran usando **Google Tink (`AES256_GCM`)** con llave maestra protegida por hardware en **Android Keystore** (`android-keystore://swipemarket_master_key`), persistidos en **Jetpack DataStore Preferences**.
   - Incluye caché en memoria `@Volatile` (`cachedAccessToken`, `cachedRefreshToken`) para evitar lecturas repetitivas a disco en cada solicitud HTTP.
4. **Renovación transparente (`data/remote/RetrofitClient.kt`):**
   - `AuthInterceptor` inyecta automáticamente el token `Bearer`.
   - Si el servidor devuelve `401 Unauthorized`, `TokenAuthenticator` (protegido con `synchronized` y un cliente Retrofit independiente para evitar ciclos infinitos) ejecuta `POST /auth/refresh`, guarda el par nuevo y reintenta la petición original sin interrumpir al usuario.
5. **Protección contra inyección SQL:** todas las consultas en `swipemarket-api` utilizan parámetros enlazados (`$1, $2, ...`) del driver `pg`.

---

## 9. Diseño UI/UX, Accesibilidad (WCAG 2.2 AA), Animaciones y Responsive

- **Paleta oficial de marca (`ui/theme/Color.kt`):**
  - Azul Marino Primario `#16213E` · Azul Acento `#1F4E8C` · Verde Validación `#1FAE59` · Ámbar Destacado `#F4B400` · Fondo Claro `#F1F4F9` · Superficie `#FFFFFF` · Texto Secundario `#5B6678` · Error `#D93025`.
  - **Tokens AA de contraste sobre claro:** `ValidGreenText` (`#137A3E`, contraste > 5.3:1) y `AmberText` (`#7D5300`, contraste > 6.5:1) para textos pequeños sobre fondos claros.
- **Identidad visual y logotipo (`ui/components/BrandLogo.kt` + `res/drawable/ic_launcher_*`):**
  - Emblema vectorial propio (tarjetas de swipe + bolsa de compra sonriente + insignia verde de verificación) implementado tanto en Jetpack Compose (`SwipeMarketLogoMark`) como en ícono adaptativo Android (`anydpi-v26` + bitmaps `mdpi`–`xxxhdpi`).
- **Accesibilidad WCAG 2.2 AA:**
  - Objetivos táctiles mínimos de `48.dp` en botones e íconos interactivos.
  - `StatusBadge` combina color + ícono semántico (no depende solo del color para personas con daltonismo).
  - `AccessibleBanner` usa `liveRegion = LiveRegionMode.Polite` para anunciar errores/sincronización en TalkBack.
  - Tarjetas agrupadas con `semantics(mergeDescendants = true)` y gestos de Swipe accesibles con `CustomAccessibilityAction` (*"Me gusta"* / *"Descartar"*).
- **Animaciones funcionales:**
  - Física de resortes (`spring`) en Splash, entrada escalonada en Bienvenida, compresión táctil `0.97f` en `AppButton`, rebote en corazón de favoritos, sellos dinámicos + expansión de botones en Swipe, transición horizontal en Registro (`AnimatedContent`) y reordenamiento fluido `.animateItem()` en listas.
- **Diseño responsive y optimización:**
  - Cuadrícula adaptable `GridCells.Adaptive(minSize = 156.dp)` en Marketplace y `ResponsiveCenteredColumn` en formularios para pantallas anchas/tablets.
  - Placeholders en una sola línea con elipsis verificados a **escala de fuente del sistema al 135%**.
  - **Coil** configurado en `SwipeMarketApp.kt` con caché de memoria (25% RAM) y disco (60 MB) compartiendo el `OkHttpClient` autenticado.

---

## 10. Dependencias de Android y del Backend (qué hace cada una)

### Dependencias Android (`SwipeMarket/gradle/libs.versions.toml` y `app/build.gradle.kts`)

| Dependencia | Versión | ¿Para qué se usa en SwipeMarket? |
|---|---|---|
| **Kotlin + KSP** | `2.2.10` / `2.2.10-2.0.2` | Lenguaje principal y procesador rápido de anotaciones para compilar DAOs de Room sin KAPT. |
| **Android Gradle Plugin (AGP)** | `9.3.3` | Sistema de compilación del proyecto Android (`minSdk 24`, `targetSdk 35`, `compileSdk 37.1`). |
| **Jetpack Compose BOM + Material 3** | `2026.02.01` | Interfaz declarativa moderna, componentes Material 3, íconos extendidos y animaciones. |
| **Navigation Compose** | `2.10.2` | Enrutamiento entre las 24 pantallas y conservación de estado en las barras de navegación por rol. |
| **Lifecycle (`runtime-compose`, `viewmodel-compose`)** | `2.11.1` | Manejo de los 27 ViewModels, `collectAsStateWithLifecycle()` y `LifecycleResumeEffect`. |
| **Room (`runtime`, `ktx`, `compiler`)** | `2.8.5` | Base de datos local SQLite con `Flow` reactivos para el modo Offline-First (12 tablas). |
| **WorkManager (`work-runtime-ktx`)** | `2.10.0` | Ejecuta `SyncWorker` garantizando la subida de cambios pendientes cuando vuelve la red. |
| **DataStore Preferences** | `1.3.0` | Almacenamiento asíncrono de preferencias de sesión (reemplazo moderno de `SharedPreferences`). |
| **Google Tink (`tink-android`)** | `1.15.0` | Cifrado autenticado AES-256-GCM respaldado por Android Keystore para proteger los JWT en `TokenStorage`. |
| **Retrofit 2 + Gson + OkHttp Logging** | `2.11.0` / `4.12.0` | Consumo tipado de la API REST, serialización JSON e interceptores/autenticador de tokens. |
| **Coil (`coil-compose`)** | `2.7.0` | Descarga asíncrona y caché de fotos de productos e imágenes privadas INE autenticadas. |
| **JUnit 4 + Coroutines Test** | `4.13.2` / `1.10.1` | Pruebas unitarias locales de lógica de negocio (`SwipeMarketUnitTest.kt`). |

### Dependencias Backend (`swipemarket-api/package.json`)

| Dependencia | Versión | ¿Para qué se usa en la API? |
|---|---|---|
| **express** | `^4.21.2` | Framework HTTP para definir rutas REST, middlewares y controladores. |
| **pg** | `^8.13.1` | Cliente oficial de PostgreSQL con *connection pooling* y consultas parametrizadas hacia Neon. |
| **jsonwebtoken** | `^9.0.2` | Firma y verificación de tokens JWT para sesiones de los 3 roles. |
| **bcryptjs** | `^2.4.3` | Generación y comparación segura de hashes de contraseñas. |
| **multer** | `^1.4.5-lts.1` | Recepción en memoria (`memoryStorage`, máx. 10 MB / 5 archivos) de fotos de productos e INE. |
| **cors** | `^2.8.6` | Habilita peticiones cross-origin para clientes web/Postman/móvil. |
| **dotenv** | `^16.4.7` | Carga variables de entorno (`DATABASE_URL`, `JWT_SECRET`) en desarrollo local sin hardcodear secretos. |
| **nodemailer** | `^6.10.0` | Servicio de envío de correos de recuperación de contraseña (con modo simulación en entorno sin SMTP). |
| **nodemon** *(dev)* | `^3.1.9` | Recarga automática del servidor al desarrollar localmente (`npm run dev`). |

---

## 11. Pruebas unitarias, colección Postman y verificación en dispositivo físico

- **Pruebas unitarias (`SwipeMarket/app/src/test/java/com/upchiapas/swipemarket/SwipeMarketUnitTest.kt`):**
  - 6 pruebas JUnit verificadas en verde (`./gradlew testDebugUnitTest`):
    1. Cálculo de distancia Haversine entre Tuxtla Gutiérrez y Suchiapa (~15–18 km).
    2. Acotamiento de puntos de recomendación en `[-5, +20]`.
    3. Prioridad de afinidad + regla de exploración 1 de cada 5 tarjetas.
    4. Validadores de correo, contraseña, teléfono y precio.
    5. Formateadores de moneda MXN, iniciales y etiquetas de estado.
    6. Mapeo legible de errores HTTP de la API (`ApiErrorMapper`).
- **Pruebas de API (`swipemarket-api/postman/SwipeMarket.postman_collection.json`):**
  - Colección completa importable en Postman con variables de entorno y pruebas de los 3 roles + privacidad `403` vs `200`.
- **Pruebas en dispositivo físico (Motorola moto g53 5G — 720×1600):**
  - Recorrido extremo a extremo de los 3 roles (18 capturas en `SwipeMarket/docs/evidencias/`).
  - Prueba real desconectando Wi-Fi → envío de mensaje en Room (`Guardado local · esperando red`) → reconexión Wi-Fi → verificación directa del registro sincronizado en Neon PostgreSQL (`Pendientes por subir: 0`).
  - Prueba de accesibilidad con fuente del sistema escalada al **135%**.
  - Resultado en Logcat: **0 cierres inesperados (`FATAL EXCEPTION`)**.

---

## 12. Cómo compilar, ejecutar en local y desplegar

### Compilar el APK Android
```bash
cd SwipeMarket
# Requiere JDK 21 y Android SDK (local.properties con sdk.dir)
./gradlew assembleDebug testDebugUnitTest
# Salida: SwipeMarket/app/build/outputs/apk/debug/app-debug.apk
```
Para apuntar a otra URL de API sin modificar código:
```bash
./gradlew assembleDebug -PSWIPEMARKET_API_URL=https://tu-api.vercel.app/
```

### Ejecutar el backend en local
```bash
cd swipemarket-api
npm install
cp .env.example .env
# Editar .env con DATABASE_URL (PostgreSQL/Neon) y JWT_SECRET
npm run migrate   # Crea las 17 tablas e inserta zonas, categorías y cuentas demo
npm start         # Arranca en http://localhost:3000
```

### Desplegar el backend en Vercel
```bash
cd swipemarket-api
npx vercel --prod
```
*(Configurar en Vercel Dashboard las variables de entorno `DATABASE_URL` y `JWT_SECRET`.)*

---

## 13. Banco de preguntas frecuentes para exposición (Q&A)

1. **¿Por qué eligieron MVVM con un ViewModel por vista?**  
   Porque separa por completo la interfaz declarativa (Compose) de la lógica de estado y acceso a datos. Tener los **27 ViewModels dedicados** (uno por pantalla) evita clases gigantes, facilita pruebas unitarias y permite sobrevivir a rotaciones de pantalla conservando el estado en `StateFlow`.

2. **¿Cómo funciona la aplicación si el usuario se queda sin internet?**  
   Usa una arquitectura **Offline-First**: las pantallas leen de **Room SQLite** (12 tablas locales). Cuando se envía un mensaje, swipe, publicación o calificación sin red, se guarda al instante en Room y se encola en `pending_sync_queue`. Al detectar reconexión mediante `NetworkMonitor` (`ConnectivityManager.NetworkCallback`) o `WorkManager` (`SyncWorker`), `SyncManager` sube los cambios automáticamente a PostgreSQL sin duplicarlos gracias al campo `client_local_id UNIQUE`.

3. **¿Cómo protegen la sesión del usuario en el teléfono?**  
   En `util/TokenStorage.kt` ciframos el Access Token y el Refresh Token con **Google Tink (`AES256_GCM`)** usando una llave maestra en **Android Keystore**, guardados en DataStore. Además, `RetrofitClient` incluye un `TokenAuthenticator` que renueva el JWT caducado en segundo plano sin sacar al usuario.

4. **¿Por qué no piden permiso de GPS para mostrar cercanía?**  
   Por diseño de privacidad y simplicidad: cada usuario elige su localidad/zona del catálogo (`zones`, con latitud y longitud central). La distancia aproximada se calcula con la **fórmula de Haversine** entre centroides, sin rastrear la ubicación exacta del dispositivo.

5. **¿Cómo garantizan que nadie vea la INE o el teléfono de un vendedor?**  
   En PostgreSQL, los documentos se guardan en `stored_files` con `scope = 'id_doc'`. El endpoint público `/media/:id` filtra estrictamente `scope = 'product'`. Las fotos de INE solo se entregan en `/admin/sellers/:id/documents/:side`, protegido con `requireAuth` y `requireRole('admin')`; cualquier otra cuenta recibe `403 Forbidden`. El perfil público del vendedor (`GET /sellers/:id/public`) omite la columna `phone`.

6. **¿Cómo aprende el modo Swipe lo que le gusta al usuario?**  
   Mediante un **motor explicable por puntos** (`recommendationService.js` y `DomainUtils.kt`): cada `Like` suma `+2`, `Dislike` resta `-1`, iniciar chat suma `+3` y confirmar un trato suma `+5` sobre la categoría y etiquetas del artículo (en el rango `[-5, +20]`), más bonos por misma zona (`+2`), recién publicado (`+1`) y reputación ≥ 4.5 (`+1`). Además, 1 de cada 5 tarjetas es exploratoria para evitar burbujas.

7. **¿Por qué usan `stored_files` (BYTEA en PostgreSQL) para las imágenes en lugar de guardar archivos en carpeta local?**  
   Porque el backend está desplegado en **Vercel Serverless**, cuyo sistema de archivos es efímero (se borra entre invocaciones). Guardar los binarios en `stored_files` dentro de Neon PostgreSQL garantiza persistencia real 100% gratuita, con `Cache-Control: immutable` de 7 días para fotos de productos y control de acceso por rol para documentos INE.

8. **¿Cómo funciona la confirmación de un trato sin pasarela de pagos?**  
   Cuando acuerdan entrega y pago por chat, inician un trato (`deals` en estado `in_progress`). Tiene dos banderas independientes: `buyer_confirmed` y `seller_confirmed`. Solo cuando **ambas partes** confirman (`PATCH /deals/:id/confirm`), el estado cambia a `confirmed` (*"Trato confirmado por ambas partes"*) y se habilita la calificación mutua (máximo 1 reseña por persona gracias a `UNIQUE(deal_id, author_id)`).

9. **¿Qué significa la versión `v26.1.0`?**  
   Sigue el esquema `vAA.PRIMARIO.SECUNDARIO`: **`26`** es el año 2026, **`1`** es el primer hito funcional completo (cambios primarios) y **`0`** indica cero parches secundarios acumulados. Está sincronizada en `build.gradle.kts` (`versionName="26.1.0"`, `versionCode=260100`), `package.json`, `GET /health`, el tag Git `v26.1.0` y el APK del Release.

10. **¿Qué mejoras de accesibilidad y rendimiento se incluyeron?**  
    Contraste WCAG 2.2 AA (`ValidGreenText`, `AmberText`), áreas táctiles mínimas de `48.dp`, íconos semánticos en badges, soporte TalkBack (`LiveRegionMode.Polite`, `CustomAccessibilityAction` en Swipe), pruebas con fuente del sistema al 135%, caché de memoria+disco en Coil, caché `@Volatile` en `TokenStorage` y carga paralela con `async` en Perfil y Panel Administrador.

11. **¿Qué diferencias hay entre las 2 bases de datos (Room vs PostgreSQL)?**  
    **Room SQLite** (12 tablas) vive dentro del celular para respuesta instantánea y trabajo sin conexión; **PostgreSQL en Neon** (17 tablas) es la fuente de verdad compartida en la nube para todos los usuarios, incluyendo tablas que el cliente móvil no almacena localmente como `refresh_tokens`, `password_resets`, `stored_files` y auditoría de moderación.

12. **¿Cómo puede otra persona probar la app hoy mismo?**  
    Solo instala **`SwipeMarket-v26.1.0.apk`** desde la pestaña **Releases** del repositorio en cualquier Android 7.0+. Ya viene preconfigurado contra `https://swipemarket-api.vercel.app/` y tiene botones de acceso rápido para probar los 3 roles en segundos.
