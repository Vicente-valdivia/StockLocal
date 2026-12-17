package cl.stocklocal.inventory

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Lob
import jakarta.persistence.Table
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant

@Entity
@Table(name = "products")
class ProductEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(nullable = false, unique = true)
    var sku: String = "",

    @Column(nullable = false)
    var name: String = "",

    @Column(length = 500)
    var description: String = "",

    @Column(nullable = false)
    var category: String = "",

    /** Precio en pesos chilenos (CLP), sin decimales. */
    @Column(nullable = false)
    var price: Int = 0,

    @Column(nullable = false)
    var stock: Int = 0,

    @Column(name = "min_stock", nullable = false)
    var minStock: Int = 0,

    @Lob
    @Column(name = "photo_base64")
    var photoBase64: String? = null,

    @Column(name = "updated_at")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "stock_movements")
class MovementEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(name = "product_id", nullable = false)
    var productId: Long = 0,

    /** ENTRADA, SALIDA o AJUSTE */
    @Column(nullable = false)
    var type: String = "",

    @Column(nullable = false)
    var quantity: Int = 0,

    @Column(name = "previous_stock", nullable = false)
    var previousStock: Int = 0,

    @Column(name = "new_stock", nullable = false)
    var newStock: Int = 0,

    var note: String = "",

    @Column(name = "user_name")
    var userName: String = "",

    @Column(name = "created_at")
    var createdAt: Instant = Instant.now()
)

interface ProductRepository : JpaRepository<ProductEntity, Long> {
    fun existsBySku(sku: String): Boolean
    fun findBySku(sku: String): ProductEntity?
}

interface MovementRepository : JpaRepository<MovementEntity, Long> {
    fun findByProductIdOrderByCreatedAtDesc(productId: Long): List<MovementEntity>
    fun findAllByOrderByCreatedAtDesc(pageable: Pageable): List<MovementEntity>
}
