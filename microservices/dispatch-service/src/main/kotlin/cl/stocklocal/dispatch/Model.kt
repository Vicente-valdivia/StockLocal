package cl.stocklocal.dispatch

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Lob
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant

object Status {
    const val PENDING = "PENDIENTE"
    const val IN_ROUTE = "EN_RUTA"
    const val DELIVERED = "ENTREGADO"
    const val CANCELLED = "CANCELADO"
    val all = listOf(PENDING, IN_ROUTE, DELIVERED, CANCELLED)

    /** Máquina de estados: qué transiciones son válidas. */
    val transitions = mapOf(
        PENDING to setOf(IN_ROUTE, CANCELLED),
        IN_ROUTE to setOf(DELIVERED, CANCELLED),
        DELIVERED to emptySet(),
        CANCELLED to emptySet()
    )
}

@Entity
@Table(name = "dispatch_items")
class DispatchItemEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,
    @Column(name = "product_id", nullable = false)
    var productId: Long = 0,
    @Column(name = "product_name", nullable = false)
    var productName: String = "",
    @Column(name = "unit_price", nullable = false)
    var unitPrice: Int = 0,
    @Column(nullable = false)
    var quantity: Int = 0
)

@Entity
@Table(name = "dispatches")
class DispatchEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(nullable = false)
    var code: String = "",

    @Column(name = "customer_name", nullable = false)
    var customerName: String = "",

    @Column(name = "customer_phone")
    var customerPhone: String = "",

    @Column(nullable = false)
    var address: String = "",

    @Column(length = 300)
    var notes: String = "",

    @Column(nullable = false)
    var status: String = Status.PENDING,

    @Column(name = "courier_id")
    var courierId: Long? = null,

    @Column(name = "courier_name")
    var courierName: String? = null,

    @Column(name = "created_by_id", nullable = false)
    var createdById: Long = 0,

    @Column(name = "created_by_name")
    var createdByName: String = "",

    @Column(nullable = false)
    var total: Long = 0,

    @Column(name = "created_at")
    var createdAt: Instant = Instant.now(),

    @Column(name = "updated_at")
    var updatedAt: Instant = Instant.now(),

    @Column(name = "delivered_at")
    var deliveredAt: Instant? = null,

    @Lob
    @Column(name = "delivery_photo")
    var deliveryPhoto: String? = null,

    @Column(name = "delivery_lat")
    var deliveryLat: Double? = null,

    @Column(name = "delivery_lng")
    var deliveryLng: Double? = null,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "dispatch_id")
    var items: MutableList<DispatchItemEntity> = mutableListOf()
)

interface DispatchRepository : JpaRepository<DispatchEntity, Long> {
    fun findAllByOrderByCreatedAtDesc(): List<DispatchEntity>
    fun findByCourierIdOrderByCreatedAtDesc(courierId: Long): List<DispatchEntity>
}
