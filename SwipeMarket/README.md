# SwipeMarket — Aplicación Móvil Android + API REST

Aplicación móvil nativa para Android (**Kotlin + Jetpack Compose + Material 3 + MVVM**) respaldada por una API REST en producción (**Node.js + Express + PostgreSQL en Neon + Vercel Serverless**) para el descubrimiento y contacto directo de productos locales en **tres categorías fijas: Ropa, Trastes y Comida casera**.

> **Proyecto escolar — Universidad Politécnica de Chiapas**
> - **Carrera:** Ingeniería en Software · **Grupo:** 4C
> - **Asignatura:** Desarrollo de Aplicaciones Móviles
> - **Integrantes:** Rey Emiliano Romero Suárez (`253439`) · Jahaziel Valencia Díaz (`253451`)

---

## 1. Propósito y reglas de negocio

SwipeMarket conecta compradores y vendedores locales validados sin intermediarios de pago, combinando un **catálogo filtrable** con un **modo Swipe personalizado** que aprende preferencias por categoría y etiquetas, priorizando cercanía por zona (cálculo Haversine entre centroides de localidad, **sin GPS ni rastreo en tiempo real**).

| Incluido en la aplicación | Fuera de alcance (por especificación) |
|---|---|
| 3 categorías fijas: **Ropa**, **Trastes** y **Comida casera** | Pagos integrados, carrito de compras o envíos |
| Validación manual de vendedores con identificación oficial revisada solo por el Administrador (`"Vendedor validado"`) | Rastreo GPS en tiempo real, CURP o biometría facial |
| Chat interno sin exponer teléfonos, con respuestas automáticas configurables por vendedor | Creación dinámica de categorías por el administrador |
| Trato directo con confirmación bilateral (`"Trato confirmado por ambas partes"`) y calificación mutua | Bienes raíces, subastas o pasarelas bancarias |
| **Persistencia híbrida Offline-First:** Room SQLite local + sincronización automática a PostgreSQL en la nube | Almacenamiento de credenciales en texto plano |

---

## 2. Arquitectura y stack tecnológico

- **Cliente móvil (`SwipeMarket/`):** Kotlin 2.2 · Jetpack Compose (Material 3) · Navigation Compose · Arquitectura **MVVM estricta con 1 ViewModel dedicado por vista (27 ViewModels)** · Room SQLite (12 entidades locales) · WorkManager + `ConnectivityManager.NetworkCallback` (sincronización automática al recuperar red) · DataStore + Google Tink AES-256-GCM / Android Keystore (`util/TokenStorage.kt`) · Retrofit 2 + OkHttp (`AuthInterceptor` + `TokenAuthenticator` con rotación de refresh tokens) · Coil 2.7.
- **Servidor y nube (`swipemarket-api/`):** Node.js 20+ · Express 4 · PostgreSQL administrado en **Neon** (17 tablas relacionales + almacenamiento binario `stored_files` para imágenes públicas y documentos privados de identidad) · JWT (30 min) + Refresh Token con hash SHA-256 (30 días) · Despliegue gratuito en **Vercel Serverless**:
  - **URL en producción:** `https://swipemarket-api.vercel.app`
  - **Verificación de salud:** `GET https://swipemarket-api.vercel.app/health`

### Estructura del proyecto Android (`com.upchiapas.swipemarket`)

```text
app/src/main/java/com/upchiapas/swipemarket/
├── SwipeMarketApp.kt          # Contenedor de dependencias, Room, SyncManager y Coil autenticado
├── MainActivity.kt            # Punto de entrada edge-to-edge con Material 3
├── model/                     # Modelos de dominio (Auth, Product, Chat/Deal, Admin/Sync, ApiResult)
├── data/
│   ├── local/                 # Base local Room SQLite (12 Entities, DAOs, SwipeMarketDatabase)
│   ├── remote/                # Retrofit (SwipeMarketApi), DTOs, OkHttp AuthInterceptor/Authenticator
│   ├── repository/            # 8 repositorios Offline-First (Room + API REST)
│   └── sync/                  # SyncManager + SyncWorker (WorkManager) para subida automática
├── util/
│   ├── TokenStorage.kt        # Almacenamiento cifrado de JWT/Refresh con Tink AES-256 + DataStore
│   ├── NetworkMonitor.kt      # Detector reactivo de conectividad (NetworkCallback)
│   └── DomainUtils.kt         # HaversineUtil, RecommendationEngine, Validators, Formatters
├── viewmodel/                 # 27 ViewModels dedicados (1 archivo por cada pantalla) + factory helper
├── navigation/                # AppNavGraph.kt (rutas tipadas para los 3 roles y 9 sprints)
└── ui/
    ├── theme/                 # Paleta oficial (#16213E, #1F4E8C, #1FAE59, #F4B400, #F1F4F9, #D93025)
    ├── components/            # Componentes reutilizables, tarjetas, pills y RoleBottomBar (4 tabs/rol)
    └── views/                 # 27 vistas organizadas por módulo (auth, feed, swipe, detail, chat, deal, profile, seller, admin)
```

Consulta los documentos técnicos detallados:
- [docs/ARQUITECTURA_MVVM.md](docs/ARQUITECTURA_MVVM.md) — Mapa completo de capas, los 27 ViewModels y motor Offline-First.
- [docs/PROYECTO_ESCOLAR.md](docs/PROYECTO_ESCOLAR.md) — Memoria académica, esquema BD, pruebas unitarias y protocolo de pruebas en dispositivo real.
- [../swipemarket-api/postman/SwipeMarket.postman_collection.json](../swipemarket-api/postman/SwipeMarket.postman_collection.json) — Colección lista para importar en Postman.

---

## 3. Cuentas de demostración (3 roles activos en producción)

La pantalla de inicio de sesión incluye accesos rápidos para evaluar los tres roles contra la base de datos en la nube:

| Rol | Correo | Contraseña | Vistas principales |
|---|---|---|---|
| **Cliente** | `cliente@swipemarket.mx` | `Cliente123!` | Marketplace, Swipe, Favoritos, Detalle, Chat, Tratos, Calificaciones, Perfil |
| **Vendedor validado** | `vendedor@swipemarket.mx` | `Vendedor123!` | Mi catálogo, Publicar producto, Respuesta automática, Mensajes, Tratos, Perfil |
| **Vendedor en revisión** | `aspirante@swipemarket.mx` | `Vendedor123!` | Estado de validación de vendedor pendiente con INE cargada |
| **Administrador** | `admin@swipemarket.mx` | `Admin1234!` | Dashboard KPIs, Revisar vendedores (INE + teléfono privado), Revisar productos, Reportes, Gestión de cuentas |

---

## 4. Compilación y ejecución

### Requisitos
- Android Studio Ladybug / Meerkat o superior con **JDK 21** y Android SDK.
- Dispositivo físico Android (API 24+) o emulador con acceso a internet.

### Compilar APK y ejecutar pruebas unitarias
```powershell
cd SwipeMarket
.\gradlew.bat assembleDebug testDebugUnitTest
```
- El APK generado se guarda en `app/build/outputs/apk/debug/app-debug.apk`.
- Por defecto apunta a `https://swipemarket-api.vercel.app/`. Para apuntar a otro entorno sin tocar código:
  ```powershell
  .\gradlew.bat assembleDebug -PSWIPEMARKET_API_URL=https://tu-servidor.vercel.app/
  ```
- Pruebas unitarias verificadas: **6/6 en verde** (`HaversineUtil`, `RecommendationEngine`, `Formatters`, `Validators`, `ApiErrorMapper`).

### Ejecutar backend en local (opcional)
```powershell
cd swipemarket-api
npm install
copy .env.example .env   # Configurar DATABASE_URL y JWT_SECRET
npm start
```

---

## 5. Evidencias reales en dispositivo físico (Motorola moto g53 5G)

Todas las capturas fueron obtenidas directamente sobre un **Motorola moto g53 5G (720×1600)** conectado a la API en producción y PostgreSQL en Neon, registrando **0 cierres inesperados (`FATAL EXCEPTION`) en Logcat**.

| Bienvenida | Marketplace (Cliente) | Detalle del producto | Modo Swipe |
|---|---|---|---|
| ![Bienvenida](docs/evidencias/01_bienvenida.png) | ![Marketplace](docs/evidencias/03_marketplace_cliente.png) | ![Detalle](docs/evidencias/04_detalle_producto.png) | ![Swipe](docs/evidencias/06_swipe_deck.png) |

### Prueba de persistencia local (Room) y sincronización automática al reconectar

| 1. Sin Wi-Fi (guardado local en Room) | 2. Wi-Fi reconectado (auto-sync a Neon) | 3. Perfil (`Pendientes por subir: 0`) |
|---|---|---|
| ![Modo Offline](docs/evidencias/09_modo_offline_pendiente.png) | ![Reconexión Auto-Sync](docs/evidencias/10_reconexion_autosync.png) | ![Perfil Sincronizado](docs/evidencias/11_perfil_cliente.png) |

### Módulos de Vendedor y Administrador

| Catálogo Vendedor | Trato Confirmado | Panel Administrador | Revisión privada de INE |
|---|---|---|---|
| ![Catálogo](docs/evidencias/12_vendedor_catalogo.png) | ![Trato](docs/evidencias/14_vendedor_tratos.png) | ![Admin Dashboard](docs/evidencias/15_admin_dashboard.png) | ![INE Admin](docs/evidencias/16_admin_revisar_vendedor.png) |
