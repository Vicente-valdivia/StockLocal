package cl.stocklocal.dispatch

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size

data class ItemRequest(
    @field:Positive(message = "Producto inválido") val productId: Long,
    @field:Positive(message = "La cantidad debe ser mayor a cero") val quantity: Int
)

data class CreateDispatchRequest(
    @field:NotBlank(message = "El nombre del cliente es obligatorio")
    @field:Size(max = 100, message = "Nombre demasiado largo")
    val customerName: String,
    @field:Pattern(regexp = "^\\+?[0-9 ]{8,15}$", message = "Teléfono inválido")
    val customerPhone: String,
    @field:NotBlank(message = "La dirección es obligatoria")
    @field:Size(max = 200, message = "Dirección demasiado larga")
    val address: String,
    @field:Size(max = 300, message = "Las notas admiten hasta 300 caracteres") val notes: String = "",
    val courierId: Long? = null,
    val courierName: String? = null,
    @field:NotEmpty(message = "Debes agregar al menos un producto")
    val items: List<@Valid ItemRequest>
)

data class UpdateDispatchRequest(
    @field:NotBlank(message = "El nombre del cliente es obligatorio") val customerName: String,
    @field:Pattern(regexp = "^\\+?[0-9 ]{8,15}$", message = "Teléfono inválido") val customerPhone: String,
    @field:NotBlank(message = "La dirección es obligatoria") val address: String,
    @field:Size(max = 300, message = "Las notas admiten hasta 300 caracteres") val notes: String = "",
    val courierId: Long? = null,
    val courierName: String? = null
)

data class StatusRequest(
    @field:Pattern(regexp = "PENDIENTE|EN_RUTA|ENTREGADO|CANCELADO", message = "Estado inválido")
    val status: String,
    val photoBase64: String? = null,
    @field:DecimalMin("-90.0") @field:DecimalMax("90.0") val latitude: Double? = null,
    @field:DecimalMin("-180.0") @field:DecimalMax("180.0") val longitude: Double? = null
)

data class DispatchItemDto(val productId: Long, val productName: String, val unitPrice: Int, val quantity: Int)

data class DispatchDto(
    val id: Long,
    val code: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val notes: String,
    val status: String,
    val courierId: Long?,
    val courierName: String?,
    val createdByName: String,
    val total: Long,
    val createdAt: String,
    val updatedAt: String,
    val deliveredAt: String?,
    val deliveryPhotoBase64: String?,
    val deliveryLat: Double?,
    val deliveryLng: Double?,
    val items: List<DispatchItemDto>
)

data class SummaryDto(
    val pending: Int,
    val inRoute: Int,
    val delivered: Int,
    val cancelled: Int,
    val deliveredAmount: Long
)

/** La foto del comprobante solo se incluye en el detalle para no inflar el listado. */
fun DispatchEntity.toDto(includePhoto: Boolean) = DispatchDto(
    id = id, code = code, customerName = customerName, customerPhone = customerPhone,
    address = address, notes = notes, status = status, courierId = courierId, courierName = courierName,
    createdByName = createdByName, total = total, createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(), deliveredAt = deliveredAt?.toString(),
    deliveryPhotoBase64 = if (includePhoto) deliveryPhoto else null,
    deliveryLat = deliveryLat, deliveryLng = deliveryLng,
    items = items.map { DispatchItemDto(it.productId, it.productName, it.unitPrice, it.quantity) }
)
