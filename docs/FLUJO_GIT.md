# Flujo de Git y GitHub

La pauta exige un repositorio **público** con **commits reales** que evidencien tu trabajo, y penaliza cambios
posteriores a la fecha límite. Por eso este ZIP **no incluye una carpeta `.git`**: un historial debe reflejar tu
trabajo y tus fechas, no uno fabricado.

## Primera subida
```bash
cd StockLocal
git init -b main
git add .
git commit -m "chore: estructura inicial del proyecto StockLocal"
git remote add origin https://github.com/<tu-usuario>/<tu-repo>.git
git push -u origin main
```

## Recomendación para dejar historial coherente
Si subes todo de una vez quedará **un solo commit**. Para mostrar progreso real, haz commits por bloque
mientras revisas y pruebas cada parte (y ejecutas la app):

```bash
git add microservices/common microservices/auth-service
git commit -m "feat(backend): auth-service con JWT, registro, login y recuperación"

git add microservices/inventory-service
git commit -m "feat(backend): inventory-service con productos y movimientos de stock"

git add microservices/dispatch-service
git commit -m "feat(backend): dispatch-service con estados y descuento de stock"

git add app/src/main/java/cl/stocklocal/app/domain
git commit -m "feat(app): dominio POO con roles, tipos de movimiento y validadores"

git add app/src/main/java/cl/stocklocal/app/data app/src/main/java/cl/stocklocal/app/di
git commit -m "feat(app): capa de datos con Retrofit, Room y DataStore"

git add app/src/main/java/cl/stocklocal/app/viewmodel
git commit -m "feat(app): ViewModels con estado desacoplado"

git add app/src/main
git commit -m "feat(app): pantallas Compose, navegación, cámara y GPS"

git add app/src/test
git commit -m "test(app): pruebas unitarias de dominio, ViewModels y repositorios"

git add keystore app/build.gradle.kts
git commit -m "build: firma release con keystore"

git add README.md docs
git commit -m "docs: README, plan Trello y mapeo de la pauta"
git push
```
Idealmente usa ramas (`feature/...`) y *pull requests* e *issues* enlazados a las tarjetas de Trello.

## Importante
- **No hagas push después de la fecha límite** (penalización automática).
- Completa en el README tu nombre, URL del repositorio y tabla de commits.
