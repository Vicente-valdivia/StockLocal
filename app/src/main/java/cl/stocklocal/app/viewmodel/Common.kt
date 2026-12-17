package cl.stocklocal.app.viewmodel

import cl.stocklocal.app.domain.model.AppException
import kotlinx.coroutines.CancellationException

/** Mensaje apto para mostrar al usuario a partir de cualquier error. */
fun Throwable.userMessage(): String =
    (this as? AppException)?.message ?: "Ocurrió un error inesperado. Intenta nuevamente."

/** Como `runCatching`, pero deja pasar la cancelación de corrutinas (no se debe tragar). */
suspend inline fun <T> runCatchingApp(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
