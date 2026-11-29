# Historial de cambios (Changelog)

## Política de versionado — `vAA.PRIMARIO.SECUNDARIO`

Este proyecto utiliza el esquema **`vAA.PRIMARIO.SECUNDARIO`** (`año.cambios_primarios.cambios_secundarios`):

| Segmento | Significado | Ejemplo (`v26.1.0`) |
|---|---|---|
| **`AA`** | Últimos dos dígitos del año calendario en que se libera la versión. | **`26`** (Año 2026) |
| **`PRIMARIO`** | Cambios primarios / hitos funcionales mayores (nuevos módulos, arquitectura, API o cambios incompatibles). | **`1`** (Primera liberación completa de producción con los 9 sprints) |
| **`SECUNDARIO`** | Cambios secundarios (correcciones de errores, ajustes de interfaz, mejoras de accesibilidad o rendimiento). | **`0`** (Línea base estable sin parches posteriores) |

### Dónde se sincroniza esta versión en el repositorio
- **App Android:** `SwipeMarket/app/build.gradle.kts` → `versionName = "26.1.0"` y `versionCode = 260100` (`AA` + `PP` + `SS`).
- **API REST:** `swipemarket-api/package.json` (`"version": "26.1.0"`) y endpoints `GET /` y `GET /health`.
- **Control de versiones y entregas:** Etiqueta anotada en Git (`git tag v26.1.0`) y Release oficial en GitHub con `SwipeMarket-v26.1.0.apk`.

---

## [v26.1.0] — 2026

### Cambios primarios (Liberación completa de producción)
- **Aplicación móvil Android nativa (`SwipeMarket/`):**
  - Implementación en Kotlin + Jetpack Compose + Material 3 bajo arquitectura **MVVM estricta** con **27 ViewModels dedicados** (uno por vista) y 13 archivos de pantalla para los 3 roles (`Cliente`, `Vendedor`, `Administrador`).
  - Flujos completos de los 9 sprints: Bienvenida, Login/Registro/Recuperación de contraseña, Validación de vendedor con INE, Publicación y catálogo de vendedor, Marketplace filtrable por cercanía Haversine (sin GPS), Modo Swipe con motor de recomendación por puntos, Favoritos, Detalle de producto, Chat interno con respuestas automáticas, Tratos con confirmación bilateral, Calificaciones mutuas, Reportes y Panel Administrador.
  - **Motor Offline-First real:** base de datos local **Room SQLite** (12 entidades) + cola `pending_sync_queue` + sincronización automática en segundo plano con **WorkManager** y `ConnectivityManager.NetworkCallback`.
  - **Seguridad móvil:** cifrado de sesión y tokens JWT/Refresh mediante **Google Tink (AES-256-GCM) + Android Keystore** en `util/TokenStorage.kt` con renovación automática en `TokenAuthenticator`.
- **API REST y nube (`swipemarket-api/`):**
  - Servidor Node.js 20 + Express 4 desplegado en **Vercel Serverless** (`https://swipemarket-api.vercel.app`) conectado a **PostgreSQL administrado en Neon** con **17 tablas relacionales**.
  - Almacenamiento binario `stored_files` con caché público inmutable (`Cache-Control: max-age=604800, immutable`) para fotos de productos y acceso restringido (`403` a no-admins) para documentos INE.
  - Colección Postman completa en `swipemarket-api/postman/SwipeMarket.postman_collection.json`.
- **Identidad visual, UX/UI y accesibilidad (WCAG 2.2 AA):**
  - Logotipo vectorial oficial de SwipeMarket e ícono adaptativo Android (`ic_launcher`, `anydpi-v26` + `mdpi`–`xxxhdpi`).
  - Paleta oficial de diseño con contrastes AA verificados, etiquetas TalkBack, acciones personalizadas en Swipe, animaciones físicas con `spring`, soporte responsive y pruebas con tipografía escalada al 135%.
- **Documentación y verificación:**
  - 6 pruebas unitarias JUnit en verde (`HaversineUtil`, `RecommendationEngine`, `Validators`, `Formatters`, `ApiErrorMapper`).
  - Validación completa en dispositivo físico (**Motorola moto g53 5G**) con 18 evidencias visuales reales y 0 cierres inesperados en Logcat.
  - Informe técnico completo en Word/PDF (`docs/SwipeMarket_Informe_Tecnico.pdf`) y guía técnica de estudio (`GUIA_DE_ESTUDIO.md`).
