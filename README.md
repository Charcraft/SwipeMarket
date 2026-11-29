<div align="center">
  <img src="SwipeMarket/docs/evidencias/00_logo_swipemarket.png" alt="Logo SwipeMarket" width="112" />
  <h1>SwipeMarket <code>v26.1.0</code></h1>
  <p><strong>Marketplace local con descubrimiento tipo Swipe, chat interno y trato directo sin intermediarios.</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Versi%C3%B3n-v26.1.0-16213E?style=flat-square" alt="Versión v26.1.0" />
    <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose%20M3-1F4E8C?style=flat-square" alt="Android Kotlin Compose" />
    <img src="https://img.shields.io/badge/Arquitectura-MVVM%20%2B%20Offline--First-1FAE59?style=flat-square" alt="MVVM Offline-First" />
    <img src="https://img.shields.io/badge/Backend-Node.js%20%2B%20PostgreSQL%20(Neon)-F4B400?style=flat-square" alt="Node.js PostgreSQL" />
  </p>
</div>

---

> **Proyecto académico — Universidad Politécnica de Chiapas**
> - **Carrera:** Ingeniería en Software · **Grupo:** 4C
> - **Asignatura:** Desarrollo de Aplicaciones Móviles
> - **Autores:** Rey Emiliano Romero Suárez (`253439`) · Jahaziel Valencia Díaz (`253451`)
> - **Versión actual:** `v26.1.0` (`año.cambios_primarios.cambios_secundarios`)

---

## Guías y accesos rápidos

| Recurso | Descripción |
|---|---|
| **[GUIA_DE_ESTUDIO.md](GUIA_DE_ESTUDIO.md)** | **Guía completa de estudio y exposición:** explica dónde está cada archivo, cómo funciona la API, las 2 bases de datos (Room + PostgreSQL), los 27 ViewModels, dependencias, seguridad, versionado `v26.1.0` y preguntas frecuentes de evaluación. |
| **[Releases (`v26.1.0`)](https://github.com/Charcraft/SwipeMarket/releases/tag/v26.1.0)** | Descarga directa del instalador **`SwipeMarket-v26.1.0.apk`** listo para probar en cualquier teléfono Android 7.0+ (API 24+). |
| **[Informe Técnico PDF](docs/SwipeMarket_Informe_Tecnico.pdf)** | Documento técnico formal (11 páginas) con arquitectura, esquema de datos, pruebas y 18 evidencias en dispositivo real ([versión Word](docs/SwipeMarket_Informe_Tecnico.docx)). |
| **[CHANGELOG.md](CHANGELOG.md)** | Política de versionado `vAA.PRIMARIO.SECUNDARIO` e historial de liberación. |
| **[API en Producción](https://swipemarket-api.vercel.app/health)** | Servidor REST en vivo conectado a PostgreSQL en Neon (`GET /health`). |

---

## ¿Qué hace SwipeMarket?

SwipeMarket conecta compradores y vendedores locales validados en **tres categorías fijas (`Ropa`, `Trastes` y `Comida casera`)**, combinando un catálogo filtrable con un **modo Swipe personalizado** que aprende intereses por categoría y etiquetas, priorizando cercanía por localidad (fórmula de Haversine entre centroides de zona, **sin rastreo GPS**).

- **3 roles completos:** `Cliente`, `Vendedor` (con validación manual de identidad) y `Administrador`.
- **Trato directo persona a persona:** sin pasarelas de pago ni comisiones; incluye chat interno (sin exponer teléfonos), respuestas automáticas, confirmación bilateral de trato en 2 pasos y calificación mutua.
- **Arquitectura híbrida Offline-First:** todo se guarda primero en **Room SQLite** en el teléfono y se sincroniza automáticamente con **PostgreSQL (Neon)** vía **WorkManager** al detectar conexión.

---

## Arquitectura general del sistema

```mermaid
flowchart LR
    subgraph Android["App Android (SwipeMarket/) — MVVM"]
        UI["Jetpack Compose + M3\n(27 pantallas / 3 roles)"]
        VM["27 ViewModels dedicados\n(1 archivo por vista)"]
        REPO["8 Repositorios Offline-First"]
        ROOM[("Room SQLite\n12 tablas + Cola Sync")]
        WORK["SyncManager + WorkManager\n+ NetworkCallback"]
        TINK["TokenStorage\n(Google Tink AES-256 + Keystore)"]
        UI <--> VM <--> REPO
        REPO <--> ROOM
        REPO <--> WORK
        REPO <--> TINK
    end

    subgraph Cloud["Backend en la Nube (swipemarket-api/)"]
        API["Node.js + Express 4\nVercel Serverless\nswipemarket-api.vercel.app"]
        PG[("PostgreSQL (Neon)\n17 tablas + stored_files")]
        API <--> PG
    end

    REPO <-->|"HTTPS JSON + JWT Bearer"| API
    WORK -->|"Auto-sync al reconectar"| API
```

---

## Estructura del repositorio

```text
SwipeMarket/
├── README.md                          # Resumen ejecutivo y guía rápida (este archivo)
├── GUIA_DE_ESTUDIO.md                 # Guía detallada de estudio de todo el código y arquitectura
├── CHANGELOG.md                       # Convención de versionado v26.1.0 e historial de cambios
├── .gitignore                         # Reglas de exclusión (secretos, builds, node_modules)
├── docs/
│   ├── SwipeMarket_Informe_Tecnico.pdf   # Informe técnico final (11 páginas con evidencias)
│   └── SwipeMarket_Informe_Tecnico.docx  # Versión editable en Word
├── SwipeMarket/                       # Proyecto Android (Kotlin + Jetpack Compose + Room + MVVM)
│   ├── app/build.gradle.kts           # Configuración Android (versionName = "26.1.0", minSdk 24)
│   ├── gradle/libs.versions.toml      # Catálogo centralizado de dependencias Android
│   ├── docs/                          # Documentación técnica MVVM + 18 capturas en moto g53 5G
│   └── app/src/main/java/com/upchiapas/swipemarket/
│       ├── SwipeMarketApp.kt          # AppContainer (DI manual), Coil cache y SyncManager
│       ├── MainActivity.kt            # Entry point edge-to-edge Material 3
│       ├── model/                     # 5 archivos de modelos de dominio
│       ├── data/                      # local (Room), remote (Retrofit/OkHttp), repository (8), sync
│       ├── viewmodel/                 # 27 ViewModels dedicados (uno por cada vista)
│       ├── navigation/                # AppNavGraph.kt (rutas tipadas para los 3 roles)
│       ├── ui/                        # theme, components (BrandLogo, Design), views (13 archivos)
│       └── util/                      # TokenStorage (Tink), NetworkMonitor, DomainUtils
└── swipemarket-api/                   # Backend REST (Node.js + Express + PostgreSQL + Vercel)
    ├── package.json                   # Dependencias y versión 26.1.0
    ├── vercel.json                    # Configuración de despliegue serverless
    ├── .env.example                   # Plantilla de variables de entorno (sin secretos)
    ├── api/index.js                   # Punto de entrada Serverless para Vercel
    ├── postman/                       # Colección Postman lista para importar y probar
    └── src/
        ├── app.js / index.js          # App Express, CORS, /health y arranque local
        ├── routes/index.js            # 38 endpoints REST agrupados por módulo
        ├── controllers/               # 8 controladores (auth, catalog, seller, product, swipe, chat, deal, admin)
        ├── services/                  # recommendationService, storageService, tokenService, emailService
        ├── middleware/                # auth.js (JWT + roles) y errorHandler.js
        └── db/                        # schema.sql (17 tablas), bootstrap.js (seed) y pool pg
```

---

## Cómo probar la aplicación en 2 minutos

### Opción A: Instalar el APK directamente en un teléfono Android (recomendado)
1. Descarga **`SwipeMarket-v26.1.0.apk`** desde la sección **[Releases (`v26.1.0`)](https://github.com/Charcraft/SwipeMarket/releases/tag/v26.1.0)**.
2. Instálalo en cualquier teléfono Android 7.0 o superior (si Android pregunta, permite *"Instalar apps desconocidas"*).
3. Abre **SwipeMarket**: se conecta automáticamente a la API en vivo (`https://swipemarket-api.vercel.app/`).
4. Puedes registrar una cuenta nueva o usar los **botones de acceso rápido** en el Login:

| Rol | Correo | Contraseña | Qué probar |
|---|---|---|---|
| **Cliente** | `cliente@swipemarket.mx` | `Cliente123!` | Marketplace, filtros, Swipe, favoritos, chat, modo sin conexión, tratos y perfil |
| **Vendedor validado** | `vendedor@swipemarket.mx` | `Vendedor123!` | Mi catálogo, publicar artículo, respuesta automática, mensajes y tratos |
| **Vendedor en revisión** | `aspirante@swipemarket.mx` | `Vendedor123!` | Estado de validación de identidad pendiente con INE cargada |
| **Administrador** | `admin@swipemarket.mx` | `Admin1234!` | Panel KPIs interactivo, revisión privada de INE y teléfono, aprobar productos, reportes y gestión de cuentas |

### Opción B: Compilar desde código fuente
```bash
# 1. Compilar APK y correr pruebas unitarias (requiere JDK 21 y Android SDK)
cd SwipeMarket
./gradlew assembleDebug testDebugUnitTest

# 2. (Opcional) Correr el backend localmente
cd ../swipemarket-api
npm install
cp .env.example .env   # Configura tu DATABASE_URL de PostgreSQL y JWT_SECRET
npm run migrate        # Crea las 17 tablas y carga datos demo
npm start
```

---

## Convención de versionado (`v26.1.0`)

Seguimos la estructura **`vAA.PRIMARIO.SECUNDARIO`** (`año.cambios_primarios.cambios_secundarios`):
- **`26`**: año **2026**.
- **`1`**: primera versión funcional completa de producción (cambios primarios).
- **`0`**: sin parches menores acumulados sobre este hito (cambios secundarios).

Más detalles sobre cómo evolucionar versiones (`v26.1.1`, `v26.2.0`, `v27.0.0`) están documentados en [CHANGELOG.md](CHANGELOG.md) y [GUIA_DE_ESTUDIO.md](GUIA_DE_ESTUDIO.md#2-esquema-de-versionado-v2610).

---

## Capturas reales en dispositivo físico (Motorola moto g53 5G)

| Bienvenida | Marketplace | Detalle de producto | Modo Swipe |
|---|---|---|---|
| ![Bienvenida](SwipeMarket/docs/evidencias/01_bienvenida.png) | ![Marketplace](SwipeMarket/docs/evidencias/03_marketplace_cliente.png) | ![Detalle](SwipeMarket/docs/evidencias/04_detalle_producto.png) | ![Swipe](SwipeMarket/docs/evidencias/06_swipe_deck.png) |

| Sin conexión (Room) | Auto-sync al reconectar | Publicar producto | Panel Administrador |
|---|---|---|---|
| ![Offline](SwipeMarket/docs/evidencias/09_modo_offline_pendiente.png) | ![Online Sync](SwipeMarket/docs/evidencias/10_reconexion_autosync.png) | ![Publicar](SwipeMarket/docs/evidencias/13_vendedor_publicar.png) | ![Admin](SwipeMarket/docs/evidencias/15_admin_dashboard.png) |
