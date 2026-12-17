# Mapeo de la pauta de evaluación con el proyecto

Sirve de guía para la defensa: dónde está cada cosa y qué decisión la justifica.

| Indicador (peso) | Dónde verlo | Decisión / justificación |
|---|---|---|
| **IE1.3.1 POO (10%)** | `domain/model/Role.kt`, `MovementType.kt`, `AppException.kt`, `Models.kt` | `Role` es clase abstracta con 4 subclases (`AdminRole`, `WarehouseRole`, `SalesRole`, `CourierRole`) que sobrescriben permisos y descripción → **herencia + polimorfismo** (`role.can(x)` se comporta distinto por rol). `MovementType` es clase sellada: `Entry`, `Exit`, `Adjustment` implementan su propia regla `apply()` y extienden `validate()` con `super` → polimorfismo. Jerarquía de excepciones `AppException` (sellada) con subclases específicas, usada de punta a punta. |
| **IE2.3.1 Modularidad y persistencia local (10%)** | Árbol de paquetes en README §2, `data/local/` | MVVM + capas `domain` / `data` / `ui`. ViewModels dependen de **interfaces** (`domain/repository`), no de Retrofit/Room. Room = caché offline; DataStore = sesión. Inyección manual en `di/AppContainer.kt`. |
| **IE2.3.2 GitHub y Trello (10%)** | `docs/FLUJO_GIT.md`, `docs/PLAN_TRELLO.md` | Debe haber commits y tarjetas reales **hechos por ti** durante el desarrollo (ver esos documentos). |
| **IE2.4.1 Recursos nativos (15%)** | `ui/device/NativeResources.kt`, `AndroidManifest.xml` | **Cámara** (`ActivityResultContracts.TakePicture` + `FileProvider`) y **GPS** (`FusedLocationProvider`). Permisos en tiempo de ejecución, caso "denegado" manejado, fotos reducidas/comprimidas y archivo temporal borrado (`ImageUtils.kt`). Usados en `ProductFormScreen` y `DispatchDetailScreen`. |
| **IE3.1.1 App completa (15%)** | `ui/screens/`, `ui/navigation/NavGraphs.kt` | 12 pantallas más splash: login, registro, recuperar, inicio, productos (lista/detalle/formulario), despachos (lista/detalle/formulario), usuarios, perfil. Barra inferior según permisos del rol. |
| Formularios validados con íconos y mensajes | `ui/components/Components.kt` → `AppTextField` | Ícono inicial, borde rojo, ícono de error y mensaje animado. |
| Validaciones desde la lógica | `domain/validation/Validators.kt` + ViewModels | Funciones puras sin Android; la UI solo pinta el error que entrega el ViewModel. |
| Animaciones | `AppRoot.kt` (splash/transición raíz), `NavGraphs.kt` (slide+fade), `Components.kt`, `DashboardScreen.kt` (contadores), `ProductScreens.kt` (cambio de stock), `AuthScreens.kt` (pasos de recuperación) | |
| **IE3.1.2 Microservicios (20%)** | `microservices/` | 3 servicios independientes, cada uno con **su propia base H2**, endpoints REST, validación (`@Valid`), JWT y control por rol. `dispatch-service` → `inventory-service` por HTTP (`InventoryClient`) con compensación si falla el guardado local. |
| **IE3.1.3 API externa (5%)** | `data/remote/ApiFactory.kt`, `IndicatorsRepositoryImpl.kt`, `DashboardScreen.kt` | Retrofit, cliente separado sin token, error aislado. |
| **IE3.2.1 Pruebas unitarias (10%)** | `app/src/test/` | JUnit 4 + MockK + coroutines-test sobre domain, ViewModels, repositorios y mappers. Cobertura con `./gradlew jacocoLogicReport`. |
| **IE3.3.1 APK firmado (5%)** | `keystore/`, `app/build.gradle.kts` | Ver README §6. |

## Preguntas probables en la defensa
- **¿Por qué Room y además microservicios?** Room es caché para operar en lectura sin red; la verdad del negocio vive en los microservicios.
- **¿Qué pasa si se cae `inventory-service` al crear un despacho?** `InventoryClient` responde 503, la transacción local se revierte y la app muestra el mensaje; no queda nada a medias.
- **¿Y si falla el guardado después de descontar?** Se invoca `/stock/restore` (compensación) en `DispatchService.create`.
- **¿Dónde se valida que el repartidor solo toque sus despachos?** Backend: `DispatchService.findVisible`; app: `DispatchDetailViewModel.applyDispatch`.
- **Límite conocido:** el descuento remoto y el commit local no son una transacción distribuida; la compensación cubre fallos de guardado, no un corte exacto durante el commit.
