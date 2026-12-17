# Plan de trabajo en Trello (plantilla)

La pauta evalúa **actividad real** en Trello. Crea el tablero **"StockLocal — DSY1105"**, invita al profesor/ayudante
y mueve las tarjetas a medida que avances de verdad (con fechas y checklists). Este archivo es la estructura sugerida.

**Listas:** `Backlog` · `En progreso` · `En revisión / pruebas` · `Hecho`

**Etiquetas:** `app` · `backend` · `pruebas` · `documentación` · `entrega`

## Tarjetas sugeridas

| # | Tarjeta | Etiqueta | Checklist |
|---|---|---|---|
| 1 | Definir caso y alcance (inventario + despachos) | documentación | problema, usuarios, 4 roles |
| 2 | Diseño de arquitectura MVVM y modelo de datos | app | paquetes, entidades, contratos |
| 3 | Microservicio auth (login, registro, recuperación, perfil) | backend | endpoints, JWT, BCrypt, H2 |
| 4 | Microservicio inventario (CRUD, movimientos, descuento atómico) | backend | CRUD, movimientos, stock |
| 5 | Microservicio despachos (estados, llamada a inventario) | backend | máquina de estados, compensación |
| 6 | Dominio POO: roles, movimientos, excepciones | app | herencia, polimorfismo |
| 7 | Capa de datos: Retrofit + Room + DataStore | app | DTO, DAO, repositorios |
| 8 | Pantallas de acceso (login/registro/recuperar) | app | validaciones, animaciones |
| 9 | Pantallas de inventario | app | lista, detalle, formulario, cámara |
| 10 | Pantallas de despachos | app | lista, formulario, detalle, GPS |
| 11 | Usuarios y perfil | app | roles, edición |
| 12 | API externa (mindicador.cl) | app | Retrofit, UI, error aislado |
| 13 | Pruebas unitarias ≥ 80% | pruebas | domain, VM, repos; JaCoCo |
| 14 | Keystore y APK firmado | entrega | .jks, assembleRelease, verificar firma |
| 15 | README y documentación | documentación | endpoints, ejecución |
| 16 | Subida a GitHub y AVA + formulario individual | entrega | repo público, ZIP, formulario |

## Cómo registrar evidencia
- Pon **fecha de entrega** y marca los ítems del checklist cuando termines cada uno.
- Enlaza el commit o PR en la tarjeta correspondiente.
- Toma una captura del tablero final para la defensa.
