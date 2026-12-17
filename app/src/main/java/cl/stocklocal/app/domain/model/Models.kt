package cl.stocklocal.app.domain.model

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String?,
    val role: Role
)

data class Session(val token: String, val user: User)

data class Courier(val id: Long, val name: String)

/** Resultado de pedir un código de recuperación. En modo demo el servidor devuelve el código. */
data class RecoveryInfo(val message: String, val demoCode: String?)

data class Product(
    val id: Long,
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?
) {
    val isLowStock: Boolean get() = stock <= minStock
    val isOutOfStock: Boolean get() = stock == 0
}

data class ProductDraft(
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?
)

data class StockMovement(
    val id: Long,
    val productId: Long,
    val type: MovementType,
    val quantity: Int,
    val previousStock: Int,
    val newStock: Int,
    val note: String,
    val userName: String,
    val createdAt: String
)

enum class DispatchStatus(val code: String, val label: String) {
    PENDING("PENDIENTE", "Pendiente"),
    IN_ROUTE("EN_RUTA", "En ruta"),
    DELIVERED("ENTREGADO", "Entregado"),
    CANCELLED("CANCELADO", "Cancelado");

    /** Regla de negocio: transiciones permitidas (misma máquina de estados que el backend). */
    fun canMoveTo(target: DispatchStatus): Boolean = when (this) {
        PENDING -> target == IN_ROUTE || target == CANCELLED
        IN_ROUTE -> target == DELIVERED || target == CANCELLED
        DELIVERED, CANCELLED -> false
    }

    fun requireMoveTo(target: DispatchStatus) {
        if (!canMoveTo(target)) throw InvalidTransitionException(this, target)
    }

    val isFinal: Boolean get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun fromCode(code: String): DispatchStatus =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: PENDING
    }
}

data class DispatchItem(
    val productId: Long,
    val productName: String,
    val unitPrice: Int,
    val quantity: Int
) {
    val subtotal: Long get() = unitPrice.toLong() * quantity
}

data class Dispatch(
    val id: Long,
    val code: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val status: DispatchStatus,
    val courierId: Long?,
    val courierName: String?,
    val createdByName: String,
    val total: Long,
    val createdAt: String,
    val deliveredAt: String?,
    val deliveryPhotoBase64: String?,
    val deliveryLat: Double?,
    val deliveryLng: Double?,
    val items: List<DispatchItem>
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val hasLocation: Boolean get() = deliveryLat != null && deliveryLng != null
}

data class DispatchItemDraft(val productId: Long, val quantity: Int)

data class DispatchDraft(
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val courier: Courier?,
    val items: List<DispatchItemDraft>
)

data class DispatchSummary(
    val pending: Int,
    val inRoute: Int,
    val delivered: Int,
    val cancelled: Int,
    val deliveredAmount: Long
)

/** Indicador económico de la API pública mindicador.cl (dólar, UF, euro). */
data class Indicator(val name: String, val value: Double)

data class Indicators(val dollar: Indicator?, val uf: Indicator?, val euro: Indicator?)
