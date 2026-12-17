package cl.stocklocal.inventory

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size

data class ProductRequest(
    @field:NotBlank(message = "El SKU es obligatorio")
    @field:Size(min = 3, max = 30, message = "El SKU debe tener entre 3 y 30 caracteres")
    val sku: String,
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    val name: String,
    @field:Size(max = 500, message = "La descripción admite hasta 500 caracteres")
    val description: String = "",
    @field:NotBlank(message = "La categoría es obligatoria") val category: String,
    @field:Min(value = 0, message = "El precio no puede ser negativo")
    @field:Max(value = 100_000_000, message = "Precio demasiado alto")
    val price: Int,
    @field:PositiveOrZero(message = "El stock no puede ser negativo") val stock: Int = 0,
    @field:PositiveOrZero(message = "El stock mínimo no puede ser negativo") val minStock: Int = 0,
    val photoBase64: String? = null
)

data class ProductDto(
    val id: Long,
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val stock: Int,
    val minStock: Int,
    val photoBase64: String?,
    val updatedAt: String
)

data class MovementRequest(
    @field:Pattern(regexp = "ENTRADA|SALIDA|AJUSTE", message = "Tipo inválido (ENTRADA, SALIDA o AJUSTE)")
    val type: String,
    @field:PositiveOrZero(message = "La cantidad no puede ser negativa") val quantity: Int,
    @field:Size(max = 200, message = "La nota admite hasta 200 caracteres") val note: String = ""
)

data class MovementDto(
    val id: Long,
    val productId: Long,
    val type: String,
    val quantity: Int,
    val previousStock: Int,
    val newStock: Int,
    val note: String,
    val userName: String,
    val createdAt: String
)

fun ProductEntity.toDto() =
    ProductDto(id, sku, name, description, category, price, stock, minStock, photoBase64, updatedAt.toString())

fun MovementEntity.toDto() =
    MovementDto(id, productId, type, quantity, previousStock, newStock, note, userName, createdAt.toString())
