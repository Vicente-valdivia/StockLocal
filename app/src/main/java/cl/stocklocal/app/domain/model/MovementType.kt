package cl.stocklocal.app.domain.model

/**
 * Tipo de movimiento de stock. Cada subtipo implementa su propia regla ([apply]) — polimorfismo —
 * y puede endurecer la validación ([validate]) llamando a la implementación base.
 */
sealed class MovementType(val code: String, val label: String) {

    /** Calcula el stock resultante. Lanza [InsufficientStockException] si no alcanza. */
    abstract fun apply(currentStock: Int, quantity: Int, productName: String = ""): Int

    open fun validate(quantity: Int) {
        if (quantity < 0) throw ValidationException("La cantidad no puede ser negativa")
    }

    /** Valida y aplica en un solo paso. */
    fun execute(currentStock: Int, quantity: Int, productName: String = ""): Int {
        validate(quantity)
        return apply(currentStock, quantity, productName)
    }

    companion object {
        val all: List<MovementType> by lazy { listOf(Entry, Exit, Adjustment) }

        fun fromCode(code: String): MovementType =
            all.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
                ?: throw ValidationException("Tipo de movimiento desconocido: $code")
    }
}

object Entry : MovementType("ENTRADA", "Entrada") {
    override fun validate(quantity: Int) {
        super.validate(quantity)
        if (quantity == 0) throw ValidationException("La cantidad debe ser mayor a cero")
    }

    override fun apply(currentStock: Int, quantity: Int, productName: String) = currentStock + quantity
}

object Exit : MovementType("SALIDA", "Salida") {
    override fun validate(quantity: Int) {
        super.validate(quantity)
        if (quantity == 0) throw ValidationException("La cantidad debe ser mayor a cero")
    }

    override fun apply(currentStock: Int, quantity: Int, productName: String): Int {
        if (quantity > currentStock) throw InsufficientStockException(productName, currentStock, quantity)
        return currentStock - quantity
    }
}

/** Ajuste de inventario: la cantidad indicada pasa a ser el nuevo stock (conteo físico). */
object Adjustment : MovementType("AJUSTE", "Ajuste") {
    override fun apply(currentStock: Int, quantity: Int, productName: String) = quantity
}
