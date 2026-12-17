@echo off
REM Levanta los 3 microservicios en ventanas separadas (requiere JDK 17+)
cd /d %~dp0
start "auth-service" cmd /k gradlew.bat :auth-service:bootRun
start "inventory-service" cmd /k gradlew.bat :inventory-service:bootRun
start "dispatch-service" cmd /k gradlew.bat :dispatch-service:bootRun
