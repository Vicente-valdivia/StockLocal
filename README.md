# StockLocal — Control de inventario y despachos

Aplicación móvil Android (Kotlin + Jetpack Compose) con backend en microservicios (Spring Boot + Kotlin) orientada a un emprendimiento local que gestiona ventas y entregas a domicilio. Permite controlar el stock de bodega, registrar movimientos, crear despachos que descuentan inventario y confirmar entregas mediante fotografía del comprobante y ubicación GPS.

> Evaluación Final Transversal · DSY1105 — DESARROLLO DE APLICACIONES MOVILES_002D

| Campo | Detalle |
|---|---|
| **Nombre de la app** | StockLocal |
| **Integrante** | Vicente Valdivia — Sección 002D (Proyecto individual) |
| **Repositorio** | https://github.com/Vicente-valdivia/StockLocal |
| **Tablero Trello** | https://trello.com/invite/b/6b24273a18a9ec0c95461472/ATTI96a6e3ba0c55055e43801850bb72018b9B1E94C9/stocklocal-examen-final |

---

## 1. Funcionalidades

* **Acceso y cuenta:** Inicio de sesión, registro de usuarios, recuperación de contraseña mediante código de 6 dígitos (vigencia de 15 minutos) y edición de perfil.
* **Control de roles:** Cuatro perfiles con permisos diferenciados implementados en `domain/model/Role.kt` y validados en el backend:

| Permiso | Administrador | Bodeguero | Vendedor | Repartidor |
|---|:---:|:---:|:---:|:---:|
| Ver productos | Sí | Sí | Sí | No |
| Crear y editar productos | Sí | Sí | No | No |
| Eliminar productos | Sí | No | No | No |
| Registrar movimientos de stock (entrada, salida, ajuste) | Sí | Sí | No | No |
| Crear y editar despachos | Sí | No | Sí | No |
| Cancelar despachos (restituye stock) | Sí | No | Sí | No |
| Iniciar ruta y confirmar entrega (foto + GPS) | Sí | No | No | Sí (asignados) |
| Eliminar despachos y gestionar usuarios/roles | Sí | No | No | No |

* **Inventario:** CRUD de productos con fotografía desde cámara, búsqueda, filtro de bajo stock, alertas y auditoría de movimientos (usuario, fecha y variación de stock).
* **Despachos:** Creación con carrito validado contra disponibilidad, asignación de repartidor, flujo de estados (`PENDIENTE` -> `EN_RUTA` -> `ENTREGADO` o `CANCELADO`) y cálculo de total con precio vigente.
* **Tablero:** Resumen con contadores de despachos, monto total entregado, alertas de inventario bajo e indicadores económicos externos.

### Reglas de negocio principales
1. El descuento de inventario al crear un despacho es atómico (se descuenta todo el pedido o se revierte).
2. La cancelación de un despacho restituye automáticamente las unidades al stock.
3. La confirmación de entrega exige fotografía del comprobante; la ubicación GPS es opcional si se deniega el permiso.
4. Toda modificación en la cantidad de un producto queda trazada mediante un registro de movimiento.

---

### 2. Usuarios de prueba

Contraseña general para todos los perfiles: `Clave1234`

| Rol | Correo electrónico |
|---|---|
| Administrador | `admin@stocklocal.cl` |
| Bodeguero | `bodega@stocklocal.cl` |
| Vendedor | `ventas@stocklocal.cl` |
| Repartidor | `reparto@stocklocal.cl` |

## 3. Arquitectura

```text
StockLocal/
├── app/                       Aplicación Android (MVVM)
│   └── src/main/java/cl/stocklocal/app/
│       ├── domain/            Modelos, roles, movimientos, excepciones, validaciones y contratos
│       ├── data/
│       │   ├── local/         Room (caché de productos y despachos) y DataStore (sesión)
│       │   ├── remote/        Retrofit (3 microservicios propios y 1 API externa)
│       │   ├── mapper/        Conversión entre DTO, dominio y entidad
│       │   └── repository/    Repositorios con caché como fuente de verdad local
│       ├── viewmodel/         Gestión de estado con StateFlow y lógica de presentación
│       ├── ui/                Pantallas, componentes, navegación, tema y permisos en Jetpack Compose
│       └── di/                Inyección de dependencias manual (AppContainer)
├── microservices/             Backend Gradle independiente
│   ├── common/                Seguridad JWT, roles, manejo de errores y DTOs compartidos
│   ├── auth-service/          Puerto 8081: usuarios, autenticación, recuperación y roles
│   ├── inventory-service/     Puerto 8082: catálogo de productos, movimientos y control de stock
│   └── dispatch-service/      Puerto 8083: gestión de despachos y entregas
├── keystore/                  Certificado stocklocal-release.jks y archivo keystore.properties
└── docs/                      Documentación de Trello, flujo Git, arquitectura y pauta
