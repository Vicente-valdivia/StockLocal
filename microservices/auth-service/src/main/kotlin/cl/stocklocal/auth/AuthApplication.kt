package cl.stocklocal.auth

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// scanBasePackages incluye el módulo "common" (seguridad JWT y manejo de errores).
@SpringBootApplication(scanBasePackages = ["cl.stocklocal"])
class AuthApplication

fun main(args: Array<String>) {
    runApplication<AuthApplication>(*args)
}
