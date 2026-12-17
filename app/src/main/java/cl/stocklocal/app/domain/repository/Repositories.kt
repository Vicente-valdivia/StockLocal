package cl.stocklocal.app.domain.repository

import cl.stocklocal.app.domain.model.Courier
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchDraft
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.DispatchSummary
import cl.stocklocal.app.domain.model.Indicators
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.ProductDraft
import cl.stocklocal.app.domain.model.RecoveryInfo
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.domain.model.StockMovement
import cl.stocklocal.app.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Contratos de la capa de datos. Los ViewModels dependen de estas interfaces (no de Retrofit ni Room),
 * lo que permite probarlos con dobles (MockK) y cambiar la implementación sin tocar la lógica.
 */
interface AuthRepository {
    /** Sesión guardada localmente (DataStore). `null` = sin sesión. */
    val session: Flow<Session?>

    suspend fun login(email: String, password: String): Session
    suspend fun register(name: String, email: String, password: String): Session
    suspend fun requestRecovery(email: String): RecoveryInfo
    suspend fun resetPassword(email: String, code: String, newPassword: String)
    suspend fun updateProfile(name: String, phone: String?): User
    suspend fun logout()

    suspend fun users(): List<User>
    suspend fun changeRole(userId: Long, role: Role): User
    suspend fun deleteUser(userId: Long)
    suspend fun couriers(): List<Courier>
}

interface ProductRepository {
    /** Fuente única de verdad para la UI: la caché local (Room). */
    val products: Flow<List<Product>>

    fun observe(id: Long): Flow<Product?>

    /** Descarga del servidor y reemplaza la caché local. Lanza [cl.stocklocal.app.domain.model.NetworkException] sin red. */
    suspend fun refresh()

    suspend fun create(draft: ProductDraft): Product
    suspend fun update(id: Long, draft: ProductDraft): Product
    suspend fun delete(id: Long)
    suspend fun registerMovement(productId: Long, type: MovementType, quantity: Int, note: String): Product
    suspend fun movements(productId: Long): List<StockMovement>
}

interface DispatchRepository {
    val dispatches: Flow<List<Dispatch>>

    fun observe(id: Long): Flow<Dispatch?>

    suspend fun refresh()

    /** Trae el detalle completo (incluye la foto del comprobante). */
    suspend fun loadDetail(id: Long): Dispatch

    suspend fun create(draft: DispatchDraft): Dispatch
    suspend fun update(id: Long, draft: DispatchDraft): Dispatch
    suspend fun changeStatus(
        id: Long,
        status: DispatchStatus,
        photoBase64: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): Dispatch

    suspend fun delete(id: Long)
    suspend fun summary(): DispatchSummary
}

interface IndicatorsRepository {
    /** Consulta la API externa (mindicador.cl). */
    suspend fun fetch(): Indicators
}
