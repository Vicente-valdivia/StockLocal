# StockLocal — Control de inventario y despachos

Aplicación móvil Android (Kotlin + Jetpack Compose) con backend propio en microservicios (Spring Boot + Kotlin),
pensada para un **emprendimiento local** que vende productos y reparte pedidos a domicilio: controla el stock de
bodega, registra cada movimiento, arma despachos que descuentan inventario y permite al repartidor confirmar la
entrega con **foto del comprobante y ubicación GPS**.

> Evaluación Final Transversal · DSY1105 Desarrollo de Aplicaciones Móviles

| | |
|---|---|
| **Nombre de la app** | StockLocal |
| **Integrante** | ⚠️ _COMPLETAR: nombre completo, número de equipo_ (proyecto individual) |
| **Repositorio** | ⚠️ _COMPLETAR: URL de GitHub (público)_ |
| **Tablero Trello** | ⚠️ _COMPLETAR: URL del tablero_ (estructura sugerida en `docs/PLAN_TRELLO.md`) |

---

## 1. Funcionalidades

**Acceso y cuenta** — inicio de sesión, registro, recuperación de contraseña (código de 6 dígitos, vence en 15 min) y edición de perfil.

**4 roles con privilegios diferenciados** (herencia + polimorfismo en `domain/model/Role.kt`, validados también en el backend):

| Permiso | Administrador | Bodeguero | Vendedor | Repartidor |
|---|:-:|:-:|:-:|:-:|
| Ver productos | ✅ | ✅ | ✅ | — |
| Crear / editar productos | ✅ | ✅ | — | — |
| Eliminar productos | ✅ | — | — | — |
| Registrar movimientos de stock (entrada / salida / ajuste) | ✅ | ✅ | — | — |
| Crear / editar despachos | ✅ | — | ✅ | — |
| Cancelar despachos (devuelve stock) | ✅ | — | ✅ | — |
| Iniciar ruta y confirmar entrega (foto + GPS) | ✅ | — | — | ✅ (solo los asignados) |
| Eliminar despachos / gestionar usuarios y roles | ✅ | — | — | — |

**Inventario** — CRUD de productos con foto (cámara), búsqueda, filtro de stock bajo, alertas y movimientos auditados (quién, cuándo, stock antes/después).

**Despachos** — creación con carrito de productos (no permite superar el stock), asignación de repartidor, máquina de estados `PENDIENTE → EN_RUTA → ENTREGADO` (o `CANCELADO`), total calculado con el precio vigente al momento de la venta.

**Tablero** — contadores animados de despachos, monto entregado, productos bajo el mínimo e indicadores económicos (API externa).

**Reglas de negocio clave**
- El descuento de stock de un despacho es **atómico**: o se descuenta todo el pedido o nada.
- Cancelar un despacho **devuelve** el stock automáticamente.
- Un despacho solo se entrega con **foto de comprobante** (la ubicación es opcional si el usuario niega el permiso).
- El stock de un producto solo cambia mediante movimientos (queda trazabilidad).

## 2. Arquitectura

```
StockLocal/
├── app/                       App Android (MVVM)
│   └── src/main/java/cl/stocklocal/app/
│       ├── domain/            Modelos (POO), roles, tipos de movimiento, excepciones, validaciones, contratos de repositorio
│       ├── data/
│       │   ├── local/         Room (caché de productos y despachos) + DataStore (sesión)
│       │   ├── remote/        Retrofit: 3 microservicios propios + 1 API externa
│       │   ├── mapper/        DTO ⇄ dominio ⇄ entidad
│       │   └── repository/    Implementaciones (caché como fuente de verdad)
│       ├── viewmodel/         Estado de UI (StateFlow) y lógica de pantalla
│       ├── ui/                Compose: pantallas, componentes, navegación, tema, recursos nativos
│       └── di/                Inyección de dependencias manual (AppContainer)
├── microservices/             Backend (proyecto Gradle independiente)
│   ├── common/                JWT, roles, manejo de errores, DTOs compartidos
│   ├── auth-service/          :8081  usuarios, login, recuperación, roles
│   ├── inventory-service/     :8082  productos, movimientos, descuento/restitución de stock
│   └── dispatch-service/      :8083  despachos y entregas (llama a inventory-service)
├── keystore/                  stocklocal-release.jks + keystore.properties (firma del APK)
└── docs/                      Plan Trello, flujo Git, arquitectura y mapeo con la pauta
```

**Almacenamiento local vs. externo (justificación)**
- **Externo — H2 en cada microservicio** (archivo `microservices/*/data/`): fuente de verdad del negocio (usuarios, inventario, despachos). Una base por servicio.
- **Local — Room**: caché de productos y despachos para **consultar sin conexión**; se reemplaza en cada sincronización. La foto del comprobante no se cachea (pesada).
- **Local — DataStore**: token JWT y datos del usuario en sesión (preferencias pequeñas clave-valor).
- Al cerrar sesión o cambiar de usuario se vacía la caché local para no exponer datos ajenos.

**Recursos nativos (2)**: **Cámara** (foto de producto y comprobante de entrega) y **Ubicación GPS** (punto de entrega), ambos con solicitud de permisos en tiempo de ejecución y manejo del caso "permiso denegado".

**API externa**: [mindicador.cl](https://mindicador.cl/api) (dólar, euro, UF) vía Retrofit, con cliente HTTP **separado** (nunca recibe el token de la app) y fallos aislados: si cae, el resto del tablero sigue funcionando.

## 3. Endpoints

### Propios (todos con `Authorization: Bearer <token>` salvo los marcados 🔓)

**auth-service — `http://localhost:8081`**

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/auth/register` 🔓 | — | Registro (crea VENDEDOR) |
| POST | `/auth/login` 🔓 | — | Inicio de sesión → token + usuario |
| POST | `/auth/recover/request` 🔓 | — | Genera código de recuperación (modo demo lo devuelve) |
| POST | `/auth/recover/reset` 🔓 | — | Cambia la contraseña con el código |
| GET | `/users/me` | cualquiera | Perfil |
| PUT | `/users/me` | cualquiera | Editar perfil |
| GET | `/users/couriers` | Admin, Vendedor | Repartidores |
| GET | `/users` | Admin | Listar usuarios |
| PUT | `/users/{id}/role` | Admin | Cambiar rol |
| DELETE | `/users/{id}` | Admin | Eliminar usuario |

**inventory-service — `http://localhost:8082`**

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/products`, `/products/{id}` | Admin, Bodeguero, Vendedor | Consultar |
| POST | `/products` | Admin, Bodeguero | Crear |
| PUT | `/products/{id}` | Admin, Bodeguero | Editar (no modifica stock) |
| DELETE | `/products/{id}` | Admin | Eliminar |
| POST | `/products/{id}/movements` | Admin, Bodeguero | Entrada / salida / ajuste |
| GET | `/products/{id}/movements` | Admin, Bodeguero | Historial |
| GET | `/movements/recent?limit=20` | Admin, Bodeguero | Últimos movimientos |
| POST | `/stock/discount` | Admin, Vendedor | Descuento atómico (lo llama dispatch-service) |
| POST | `/stock/restore` | Admin, Vendedor | Restitución (cancelaciones) |

**dispatch-service — `http://localhost:8083`**

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/dispatches?status=` | autenticado* | Listar (*el repartidor ve solo los suyos) |
| GET | `/dispatches/summary` | autenticado | Contadores y monto entregado |
| GET | `/dispatches/{id}` | autenticado | Detalle (incluye foto) |
| POST | `/dispatches` | Admin, Vendedor | Crear (descuenta stock vía inventory-service) |
| PUT | `/dispatches/{id}` | Admin, Vendedor | Editar datos (solo pendientes) |
| PUT | `/dispatches/{id}/status` | Admin, Vendedor, Repartidor | Cambiar estado (según rol y transición) |
| DELETE | `/dispatches/{id}` | Admin | Eliminar entregados/cancelados |

Los errores devuelven `{ "status": 409, "message": "Stock insuficiente de Arroz: disponible 3, solicitado 5" }`.

### Externo
`GET https://mindicador.cl/api` → `{ uf, dolar, euro, ... }` (sin autenticación).

## 4. Cómo ejecutar

**Requisitos:** JDK 17+, Android Studio (Ladybug o superior) con SDK 35. El backend usa H2 en archivo: no necesita instalar ninguna base de datos.

**1) Levantar los microservicios** (3 puertos: 8081, 8082, 8083)
```bash
cd microservices
./start-all.sh            # Linux/Mac     |   start-all.bat en Windows
# o por separado:  ./gradlew :auth-service:bootRun   (y :inventory-service, :dispatch-service)
```
La primera vez se crean datos de ejemplo.

**2) Ejecutar la app**
- Abre la carpeta raíz `StockLocal/` en Android Studio y ejecuta el módulo `app`.
- **Emulador:** funciona tal cual (`10.0.2.2` apunta al PC).
- **Celular físico:** en `gradle.properties` cambia `stocklocal.host` por la IP de tu PC en la WiFi (ej. `192.168.1.50`), con el celular en la misma red y el firewall permitiendo los puertos 8081–8083.

**Usuarios de demostración** (contraseña `Clave1234`):

| Rol | Correo |
|---|---|
| Administrador | `admin@stocklocal.cl` |
| Bodeguero | `bodega@stocklocal.cl` |
| Vendedor | `ventas@stocklocal.cl` |
| Repartidor | `reparto@stocklocal.cl` |

**Flujo de demostración sugerido:** entrar como Vendedor → crear despacho asignando al *Repartidor Demo* (el stock baja) → entrar como Repartidor → iniciar ruta → tomar foto + ubicación → confirmar entrega → entrar como Admin y revisar usuarios/roles.

**Recuperar contraseña (modo demo):** como no hay servidor de correo, el código de 6 dígitos se muestra en pantalla (`stocklocal.dev-mode=true` en `auth-service`). Desactívalo para producción.

## 5. Pruebas unitarias

```bash
./gradlew testDebugUnitTest            # ejecuta todas las pruebas (JUnit + MockK + coroutines-test)
./gradlew jacocoLogicReport            # informe de cobertura: app/build/reports/jacoco/jacocoLogicReport/html/index.html
```
Cubren la capa de lógica: `domain` (roles, movimientos, estados, validadores), `viewmodel` (todos), `data/repository`, mappers y manejo de errores de red.

## 6. APK firmado

- **Keystore:** `keystore/stocklocal-release.jks` (alias `stocklocal`). Credenciales en `keystore/keystore.properties` (incluidas a propósito por requisito de la evaluación; en un proyecto real nunca se suben).
- **Configuración de firma:** `app/build.gradle.kts` → bloque `signingConfigs.release`.
- **Generar el APK:**
  ```bash
  ./gradlew assembleRelease
  ```
  Resultado: `app/build/outputs/apk/release/app-release.apk` → cópialo a `release/StockLocal-release.apk` y súbelo al repositorio.
- **Verificar la firma:** `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`

## 7. Evidencia de trabajo colaborativo

- Historial de commits y ramas: ver pestaña *Commits* del repositorio (flujo descrito en `docs/FLUJO_GIT.md`).
- Planificación: tablero Trello (`docs/PLAN_TRELLO.md`).

| Integrante | Commits |
|---|---|
| ⚠️ _COMPLETAR_ | _COMPLETAR_ |

## 8. Código fuente
- App móvil: `app/`
- Microservicios: `microservices/` (`common`, `auth-service`, `inventory-service`, `dispatch-service`)
- Mapeo de cada indicador de la pauta con el código: `docs/MAPEO_PAUTA.md`
