package cl.stocklocal.inventory

import cl.stocklocal.common.ApiException
import cl.stocklocal.common.AuthUser
import cl.stocklocal.common.StockItemResult
import cl.stocklocal.common.StockOpRequest
import org.springframework.boot.CommandLineRunner
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class InventoryService(
    private val products: ProductRepository,
    private val movements: MovementRepository
) {
    fun list(): List<ProductDto> = products.findAll().sortedBy { it.name.lowercase() }.map { it.toDto() }

    fun get(id: Long): ProductDto = find(id).toDto()

    @Transactional
    fun create(req: ProductRequest, user: AuthUser): ProductDto {
        val sku = req.sku.trim().uppercase()
        if (products.existsBySku(sku)) throw ApiException(HttpStatus.CONFLICT, "Ya existe un producto con el SKU $sku")
        val saved = products.save(
            ProductEntity(
                sku = sku, name = req.name.trim(), description = req.description.trim(),
                category = req.category.trim(), price = req.price, stock = 0,
                minStock = req.minStock, photoBase64 = req.photoBase64
            )
        )
        if (req.stock > 0) record(saved, "ENTRADA", req.stock, 0, req.stock, "Stock inicial", user.name)
        saved.stock = req.stock
        return products.save(saved).toDto()
    }

    /** Edita los datos del producto. El stock solo cambia mediante movimientos. */
    @Transactional
    fun update(id: Long, req: ProductRequest): ProductDto {
        val product = find(id)
        val sku = req.sku.trim().uppercase()
        val other = products.findBySku(sku)
        if (other != null && other.id != id) throw ApiException(HttpStatus.CONFLICT, "Ya existe un producto con el SKU $sku")
        product.sku = sku
        product.name = req.name.trim()
        product.description = req.description.trim()
        product.category = req.category.trim()
        product.price = req.price
        product.minStock = req.minStock
        if (req.photoBase64 != null) product.photoBase64 = req.photoBase64
        product.updatedAt = Instant.now()
        return products.save(product).toDto()
    }

    @Transactional
    fun delete(id: Long) {
        products.delete(find(id))
    }

    @Transactional
    fun move(id: Long, req: MovementRequest, user: AuthUser): ProductDto {
        val product = find(id)
        val previous = product.stock
        val updated = when (req.type) {
            "ENTRADA" -> {
                if (req.quantity == 0) throw ApiException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a cero")
                previous + req.quantity
            }
            "SALIDA" -> {
                if (req.quantity == 0) throw ApiException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a cero")
                if (req.quantity > previous) {
                    throw ApiException(HttpStatus.CONFLICT, "Stock insuficiente de ${product.name}: disponible $previous")
                }
                previous - req.quantity
            }
            else -> req.quantity // AJUSTE: la cantidad es el nuevo stock absoluto
        }
        product.stock = updated
        product.updatedAt = Instant.now()
        record(product, req.type, req.quantity, previous, updated, req.note, user.name)
        return products.save(product).toDto()
    }

    fun movementsOf(id: Long): List<MovementDto> {
        find(id)
        return movements.findByProductIdOrderByCreatedAtDesc(id).map { it.toDto() }
    }

    fun recentMovements(limit: Int): List<MovementDto> =
        movements.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit.coerceIn(1, 100))).map { it.toDto() }

    /**
     * Usado por dispatch-service. Es atómico: o se descuenta todo el pedido o no se descuenta nada.
     * Devuelve nombre y precio vigentes para que el despacho guarde una "foto" del precio.
     */
    @Transactional
    fun discount(req: StockOpRequest, user: AuthUser): List<StockItemResult> {
        val merged = req.items.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        val loaded = merged.keys.associateWith { find(it) }
        loaded.forEach { (id, product) ->
            val wanted = merged.getValue(id)
            if (wanted > product.stock) {
                throw ApiException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente de ${product.name}: disponible ${product.stock}, solicitado $wanted"
                )
            }
        }
        return merged.map { (id, qty) ->
            val product = loaded.getValue(id)
            val previous = product.stock
            product.stock = previous - qty
            product.updatedAt = Instant.now()
            products.save(product)
            record(product, "SALIDA", qty, previous, product.stock, "Despacho ${req.reference}", user.name)
            StockItemResult(product.id, product.name, product.price, qty)
        }
    }

    @Transactional
    fun restore(req: StockOpRequest, user: AuthUser): List<StockItemResult> {
        val merged = req.items.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        return merged.mapNotNull { (id, qty) ->
            // Si el producto fue eliminado mientras tanto, se omite sin fallar la cancelación.
            val product = products.findById(id).orElse(null) ?: return@mapNotNull null
            val previous = product.stock
            product.stock = previous + qty
            product.updatedAt = Instant.now()
            products.save(product)
            record(product, "ENTRADA", qty, previous, product.stock, "Cancelación ${req.reference}", user.name)
            StockItemResult(product.id, product.name, product.price, qty)
        }
    }

    private fun record(p: ProductEntity, type: String, qty: Int, previous: Int, now: Int, note: String, user: String) {
        movements.save(
            MovementEntity(
                productId = p.id, type = type, quantity = qty, previousStock = previous,
                newStock = now, note = note, userName = user
            )
        )
    }

    private fun find(id: Long): ProductEntity =
        products.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "Producto $id no encontrado") }
}

/** Carga productos de ejemplo la primera vez que arranca el servicio. */
@Component
class InventorySeeder(private val products: ProductRepository) : CommandLineRunner {
    override fun run(vararg args: String?) {
        if (products.count() > 0) return
        fun p(sku: String, name: String, cat: String, price: Int, stock: Int, min: Int) =
            products.save(
                ProductEntity(
                    sku = sku, name = name, description = "Producto de ejemplo", category = cat,
                    price = price, stock = stock, minStock = min
                )
            )
        p("ABR-001", "Arroz grado 1 (1 kg)", "Abarrotes", 1490, 60, 20)
        p("ABR-002", "Aceite vegetal (1 L)", "Abarrotes", 2290, 35, 15)
        p("BEB-001", "Bebida cola (1,5 L)", "Bebidas", 1790, 8, 12)
        p("LIM-001", "Detergente líquido (3 L)", "Limpieza", 6990, 14, 6)
    }
}
