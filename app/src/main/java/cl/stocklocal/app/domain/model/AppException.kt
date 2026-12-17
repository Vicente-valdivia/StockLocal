package cl.stocklocal.app.domain.model

/**
 * Jerarquía de excepciones de la aplicación. Todas las capas lanzan/capturan estos tipos,
 * de modo que la interfaz solo necesita mostrar [message] al usuario.
 */
sealed class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Datos que no cumplen las reglas de negocio (validación en el cliente). */
class ValidationException(message: String) : AppException(message)

/** Se intenta sacar más unidades de las que hay en bodega. */
class InsufficientStockException(
    val product: String,
    val available: Int,
    val requested: Int
) : AppException(
    if (product.isBlank()) "Stock insuficiente: disponible $available, solicitado $requested"
    else "Stock insuficiente de $product: disponible $available, solicitado $requested"
)

/** El código de rol recibido del servidor no existe en la app. */
class UnknownRoleException(code: String) : AppException("Rol desconocido: $code")

/** Una transición de estado de despacho que el negocio no permite. */
class InvalidTransitionException(from: DispatchStatus, to: DispatchStatus) :
    AppException("No se puede pasar un despacho de ${from.label} a ${to.label}")

/** Sesión inválida o expirada. */
class AuthException(message: String) : AppException(message)

/** El servidor respondió con un error (4xx/5xx). */
class ApiError(val httpCode: Int, message: String) : AppException(message)

/** No hay conexión o el servidor no responde. */
class NetworkException(message: String, cause: Throwable? = null) : AppException(message, cause)
