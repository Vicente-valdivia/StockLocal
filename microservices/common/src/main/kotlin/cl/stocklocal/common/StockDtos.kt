package cl.stocklocal.common

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Positive

/** Contrato entre dispatch-service e inventory-service para descontar / restituir stock. */
data class StockItemRequest(
    @field:Positive(message = "productId inválido") val productId: Long,
    @field:Positive(message = "La cantidad debe ser mayor a cero") val quantity: Int
)

data class StockOpRequest(
    @field:NotBlank(message = "La referencia es obligatoria") val reference: String,
    @field:NotEmpty(message = "Debe incluir al menos un producto") val items: List<@Valid StockItemRequest>
)

data class StockItemResult(
    val productId: Long,
    val name: String,
    val unitPrice: Int,
    val quantity: Int
)
