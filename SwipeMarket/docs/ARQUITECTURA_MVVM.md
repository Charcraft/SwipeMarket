# Arquitectura MVVM y Sincronización Offline-First — SwipeMarket

Este documento detalla la organización de paquetes, la separación de responsabilidades del patrón **Model–View–ViewModel (MVVM)** y el funcionamiento del motor de persistencia híbrida (**Room SQLite local + PostgreSQL en la nube**).

---

## 1. Estructura de paquetes (`com.upchiapas.swipemarket`)

El proyecto sigue una separación estricta por capas para garantizar mantenibilidad, pruebas unitarias aisladas y cumplimiento completo de la rúbrica de arquitectura móvil:

```text
com.upchiapas.swipemarket
├── SwipeMarketApp.kt                      # Application + AppContainer + ImageLoaderFactory autenticado
├── MainActivity.kt                        # Activity única con Jetpack Compose y SwipeMarketTheme
├── model/                                 # Capa Model: entidades de dominio inmutables
│   ├── ApiResult.kt                       # Sealed interface Success / Error + ApiError
│   ├── AuthModels.kt                      # User, UserRole, Zone, SellerStatus, AuthSession
│   ├── ProductModels.kt                   # Category, Product, SwipeDirection, ProductFilter
│   ├── ChatDealModels.kt                  # Conversation, ChatMessage, AutoReply, Deal, Review
│   └── AdminAndSyncModels.kt              # AdminSummary, PendingSeller, ReportItem, SyncStateSummary
├── data/                                  # Capa Data: única fuente de verdad (local + remoto)
│   ├── local/
│   │   ├── Entities.kt                    # 12 tablas Room SQLite (incluye PendingSyncEntity)
│   │   ├── Daos.kt                        # DAOs reactivos con Flow y suspend queries
│   │   └── SwipeMarketDatabase.kt         # Base de datos Room v1 (swipemarket_local.db)
│   ├── remote/
│   │   ├── RemoteDtos.kt                  # DTOs Gson + mappers DTO->Dominio + ApiErrorMapper
│   │   ├── SwipeMarketApi.kt              # Contrato Retrofit completo (35 endpoints REST)
│   │   └── RetrofitClient.kt              # OkHttp con AuthInterceptor + TokenAuthenticator
│   ├── repository/
│   │   ├── AuthRepository.kt              # Login, registro, sesión cifrada, perfil y recuperación
│   │   ├── CatalogRepository.kt           # Zonas y 3 categorías fijas con caché local
│   │   ├── ProductRepository.kt           # Feed filtrable, detalle y publicación offline-first
│   │   ├── SwipeRepository.kt             # Deck personalizado, likes/dislikes y favoritos offline-first
│   │   ├── ChatRepository.kt              # Conversaciones, mensajes offline-first y autorespuesta
│   │   ├── DealRepository.kt              # Tratos bilaterales, confirmaciones y reseñas
│   │   ├── SellerRepository.kt            # Validación de vendedor, catálogo propio y perfil público
│   │   └── AdminAndReportRepositories.kt  # Moderación de vendedores, productos, reportes y cuentas
│   └── sync/
│       ├── SyncManager.kt                 # Cola persistente Room -> API REST + Mutex + StateFlow
│       └── SyncWorker.kt                  # CoroutineWorker de WorkManager (con NetworkType.CONNECTED)
├── util/                                  # Utilidades transversales y seguridad
│   ├── TokenStorage.kt                    # Cifrado AES-256-GCM (Google Tink + Android Keystore + DataStore)
│   ├── NetworkMonitor.kt                  # Monitoreo en tiempo real mediante ConnectivityManager.NetworkCallback
│   └── DomainUtils.kt                     # HaversineUtil, RecommendationEngine, Validators, Formatters
├── viewmodel/                             # Capa ViewModel: 1 archivo dedicado por cada vista (27 ViewModels)
├── navigation/
│   └── AppNavGraph.kt                     # Grafo completo de navegación Compose para los 3 roles
└── ui/                                    # Capa View: Jetpack Compose declarativo (sin lógica de negocio)
    ├── theme/                             # Color.kt, Type.kt, Theme.kt
    ├── components/                        # DesignComponents.kt, ProductAndStateComponents.kt, RoleBottomBar.kt
    └── views/                             # 9 subpaquetes: auth, feed, swipe, detail, chat, deal, profile, seller, admin
```

---

## 2. Correspondencia 1 a 1: Vistas ↔ ViewModels (27 ViewModels dedicados)

Cada pantalla de la aplicación cuenta con su propio archivo en `viewmodel/`, exponiendo un estado inmutable `StateFlow<*UiState>` observado con `collectAsStateWithLifecycle()` en Compose:

| # | Módulo / Sprint | Vista (Composable) | ViewModel dedicado (`viewmodel/`) |
|---|---|---|---|
| 1 | Sprint 1 · Auth | `SplashScreen` | `SplashViewModel.kt` |
| 2 | Sprint 1 · Auth | `WelcomeScreen` | `WelcomeViewModel.kt` |
| 3 | Sprint 1 · Auth | `LoginScreen` | `LoginViewModel.kt` |
| 4 | Sprint 1 · Auth | `RegisterScreen` | `RegisterViewModel.kt` |
| 5 | Sprint 1 · Auth | `RecoverPasswordScreen` | `RecoverPasswordViewModel.kt` |
| 6 | Sprint 4 · Feed | `MarketplaceScreen` | `MarketplaceViewModel.kt` |
| 7 | Sprint 5 · Swipe | `SwipeCategoryScreen` | `SwipeCategoryViewModel.kt` |
| 8 | Sprint 5 · Swipe | `SwipeDeckScreen` | `SwipeDeckViewModel.kt` |
| 9 | Sprint 5 · Swipe | `FavoritesScreen` | `FavoritesViewModel.kt` |
| 10 | Sprint 4 · Detalle | `ProductDetailScreen` | `ProductDetailViewModel.kt` |
| 11 | Sprint 6 · Chat | `ConversationsScreen` | `ConversationsViewModel.kt` |
| 12 | Sprint 6 · Chat | `ChatScreen` | `ChatViewModel.kt` |
| 13 | Sprint 6 · Chat | `AutoReplyScreen` | `AutoReplyViewModel.kt` |
| 14 | Sprint 7 · Tratos | `DealsScreen` | `DealsViewModel.kt` |
| 15 | Sprint 7 · Tratos | `DealDetailScreen` | `DealDetailViewModel.kt` |
| 16 | Sprint 7 · Reseñas | `ReviewScreen` | `ReviewViewModel.kt` |
| 17 | Sprint 8 · Perfil | `ProfileScreen` | `ProfileViewModel.kt` |
| 18 | Sprint 8 · Perfil | `PublicSellerProfileScreen` | `PublicSellerProfileViewModel.kt` |
| 19 | Sprint 8 · Reportes | `ReportModalSheet` | `ReportViewModel.kt` |
| 20 | Sprint 2 · Vendedor | `SellerValidationScreen` | `SellerValidationViewModel.kt` |
| 21 | Sprint 3 · Vendedor | `SellerCatalogScreen` | `SellerCatalogViewModel.kt` |
| 22 | Sprint 3 · Vendedor | `PublishProductScreen` | `PublishProductViewModel.kt` |
| 23 | Sprint 3/8 · Admin | `AdminDashboardScreen` | `AdminDashboardViewModel.kt` |
| 24 | Sprint 3 · Admin | `AdminSellerReviewScreen` | `AdminSellerReviewViewModel.kt` |
| 25 | Sprint 3 · Admin | `AdminProductReviewScreen` | `AdminProductReviewViewModel.kt` |
| 26 | Sprint 8 · Admin | `AdminReportsScreen` | `AdminReportsViewModel.kt` |
| 27 | Sprint 8 · Admin | `AdminUsersScreen` | `AdminUsersViewModel.kt` |

*(Archivo auxiliar de soporte: `AppViewModelExt.kt` para instanciación limpia de ViewModels con `ViewModelProvider.Factory`.)*

---

## 3. Flujo de datos Offline-First y sincronización automática

SwipeMarket garantiza que **ninguna acción del usuario se pierda sin conexión** y que todos los cambios locales se suban a PostgreSQL automáticamente cuando vuelve la red:

```mermaid
flowchart LR
    UI["Vista Compose"] --> VM["ViewModel (StateFlow)"]
    VM --> REPO["Repository Offline-First"]
    REPO --> ROOM["Room SQLite (12 tablas + pending_sync)"]
    ROOM -.->|Flow reactivo inmediato| UI
    REPO -->|Con internet| API["Retrofit -> Vercel API"]
    REPO -->|Sin internet / error red| SYNC["SyncManager + WorkManager"]
    NET["NetworkMonitor (NetworkCallback)"] -->|Red restaurada| SYNC
    SYNC -->|Idempotencia client_local_id| API
    API --> PG["PostgreSQL (Neon Cloud)"]
```

### Ciclo completo de una escritura sin conexión (ej. enviar mensaje, registrar swipe o publicar producto):
1. **Guardado local inmediato:** El repositorio persiste la entidad en **Room SQLite** con estado `SyncStatus.PENDING` y genera un `client_local_id` (UUID v4) para evitar duplicados. La UI refleja el cambio al instante mostrando la etiqueta *"Guardado local · esperando red"*.
2. **Encolado durable:** `SyncManager.enqueueAction()` inserta la operación serializada en la tabla `pending_sync` y programa un `OneTimeWorkRequest` en **WorkManager** con restricción `NetworkType.CONNECTED` y reintento exponencial.
3. **Detección automática de reconexión:** `NetworkMonitor` mantiene un `ConnectivityManager.NetworkCallback` activo. En el instante en que regresa el Wi-Fi o los datos móviles, invoca `SyncManager.syncPendingNow()` protegido por un `Mutex` para evitar carreras.
4. **Subida idempotente a la nube:** Cada elemento pendiente se envía a la API REST (`https://swipemarket-api.vercel.app`). En PostgreSQL, las restricciones `UNIQUE(conversation_id, client_local_id)` y `UNIQUE(seller_id, client_local_id)` garantizan que un reintento jamás duplique registros.
5. **Confirmación y limpieza:** Al recibir `200`/`201`, Room reemplaza la clave temporal por el ID definitivo del servidor (`SyncStatus.SYNCED`), elimina la tarea de `pending_sync` y actualiza el contador reactivo a `Pendientes por subir: 0`.

---

## 4. Seguridad y privacidad

- **Almacenamiento seguro de sesión (`util/TokenStorage.kt`):** Los tokens JWT (`access_token` de 30 minutos y `refresh_token` de 30 días) se cifran con **Google Tink (`AES256_GCM`)** usando una llave maestra respaldada por **Android Keystore** antes de persistirse en Jetpack DataStore.
- **Rotación automática de tokens (`RetrofitClient.kt`):** `AuthInterceptor` inyecta el encabezado `Authorization: Bearer <token>`. Cuando un endpoint responde `401`, `TokenAuthenticator` solicita de forma sincronizada un nuevo par de tokens a `POST /auth/refresh`. Si el refresh token fue revocado o expiró, emite un evento `sessionExpired` que redirige al inicio de sesión con el aviso correspondiente.
- **Privacidad de identidad y teléfonos:**
  - Los documentos INE/pasaporte de vendedores se almacenan en PostgreSQL (`stored_files` con `is_public = FALSE`) y solo se sirven en `GET /admin/sellers/:id/documents/:side` tras validar rol `admin` (un cliente o vendedor recibe `403 Forbidden`).
  - `SwipeMarketApp` implementa `ImageLoaderFactory` para que **Coil** utilice el mismo `OkHttpClient` autenticado al mostrar los documentos en `AdminSellerReviewScreen`.
  - El teléfono de contacto del vendedor se omite completamente en los endpoints públicos de productos y perfiles.

---

## 5. Motor de recomendación y distancia sin GPS

- **Distancia aproximada (`HaversineUtil`):** Calcula kilómetros entre el centroide de la zona seleccionada por el comprador y la zona del vendedor (catálogo de 12 localidades precargadas, incluyendo Suchiapa UP Chiapas y Tuxtla Gutiérrez). La app no solicita permisos de ubicación (`ACCESS_FINE_LOCATION` ausente del `AndroidManifest.xml`).
- **Puntuación explicable (`RecommendationEngine` / `recommendationService.js`):**
  - Interacciones: `Like` = `+2`, `Dislike` = `-1`, `Iniciar chat` = `+3`, `Trato confirmado` = `+5`, acotado estrictamente al rango `[-5, 20]`.
  - Bonos dinámicos: misma zona (`+2`), publicado en las últimas 48 horas (`+1`) y vendedor con calificación `>= 4.5` (`+1`).
  - **Regla de exploración:** 1 de cada 5 tarjetas del mazo Swipe proviene de la categoría con menor puntaje para evitar burbujas de filtro.
  - **Repasar descartados:** Marca `revisited = TRUE` en `swipes` sin borrar la tabla `user_preferences`, preservando el aprendizaje del usuario.
