package cl.stocklocal.dispatch

import cl.stocklocal.common.ApiException
import cl.stocklocal.common.AuthUser
import cl.stocklocal.common.Role
import cl.stocklocal.common.StockItemRequest
import cl.stocklocal.common.StockOpRequest
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class DispatchService(
    private val repo: DispatchRepository,
    private val inventory: InventoryClient
) {

    /** Admin, bodega y ventas ven todo; el repartidor solo lo que tiene asignado. */
    private fun visibleTo(user: AuthUser): List<DispatchEntity> =
        if (user.role == Role.REPARTIDOR) repo.findByCourierIdOrderByCreatedAtDesc(user.id)
        else repo.findAllByOrderByCreatedAtDesc()

    fun list(user: AuthUser, status: String?): List<DispatchDto> =
        visibleTo(user)
            .filter { status.isNullOrBlank() || it.status == status }
            .map { it.toDto(includePhoto = false) }

    fun get(user: AuthUser, id: Long): DispatchDto = findVisible(user, id).toDto(includePhoto = true)

    fun summary(user: AuthUser): SummaryDto {
        val all = visibleTo(user)
        return SummaryDto(
            pending = all.count { it.status == Status.PENDING },
            inRoute = all.count { it.status == Status.IN_ROUTE },
            delivered = all.count { it.status == Status.DELIVERED },
            cancelled = all.count { it.status == Status.CANCELLED },
            deliveredAmount = all.filter { it.status == Status.DELIVERED }.sumOf { it.total }
        )
    }

    /**
     * Crea el despacho y descuenta el stock en inventory-service.
     * Si inventario rechaza (stock insuficiente, servicio caído) se lanza la excepción y no queda nada guardado.
     */
    @Transactional
    fun create(user: AuthUser, authHeader: String, req: CreateDispatchRequest): DispatchDto {
        if (req.courierId != null && req.courierName.isNullOrBlank()) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Falta el nombre del repartidor")
        }
        val dispatch = repo.saveAndFlush(
            DispatchEntity(
                customerName = req.customerName.trim(),
                customerPhone = req.customerPhone.trim(),
                address = req.address.trim(),
                notes = req.notes.trim(),
                courierId = req.courierId,
                courierName = req.courierName?.trim(),
                createdById = user.id,
                createdByName = user.name
            )
        )
        dispatch.code = "DSP-%05d".format(dispatch.id)

        val stockRequest = StockOpRequest(
            reference = dispatch.code,
            items = req.items.map { StockItemRequest(it.productId, it.quantity) }
        )
        val reserved = inventory.discount(authHeader, stockRequest)

        try {
            // Se muta la colección gestionada por Hibernate; reemplazarla (orphanRemoval=true) provoca error al flush.
            dispatch.items.clear()
            dispatch.items.addAll(
                reserved.map {
                    DispatchItemEntity(productId = it.productId, productName = it.name, unitPrice = it.unitPrice, quantity = it.quantity)
                }
            )
            dispatch.total = reserved.sumOf { it.unitPrice.toLong() * it.quantity }
            return repo.save(dispatch).toDto(includePhoto = false)
        } catch (e: RuntimeException) {
            // Compensación: si falla el guardado local, se devuelve el stock ya descontado.
            runCatching { inventory.restore(authHeader, stockRequest) }
            throw e
        }
    }

    @Transactional
    fun update(user: AuthUser, id: Long, req: UpdateDispatchRequest): DispatchDto {
        val dispatch = findVisible(user, id)
        if (dispatch.status != Status.PENDING) {
            throw ApiException(HttpStatus.CONFLICT, "Solo se pueden editar despachos pendientes")
        }
        if (req.courierId != null && req.courierName.isNullOrBlank()) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Falta el nombre del repartidor")
        }
        dispatch.customerName = req.customerName.trim()
        dispatch.customerPhone = req.customerPhone.trim()
        dispatch.address = req.address.trim()
        dispatch.notes = req.notes.trim()
        dispatch.courierId = req.courierId
        dispatch.courierName = req.courierName?.trim()
        dispatch.updatedAt = Instant.now()
        return repo.save(dispatch).toDto(includePhoto = false)
    }

    @Transactional
    fun changeStatus(user: AuthUser, authHeader: String, id: Long, req: StatusRequest): DispatchDto {
        val dispatch = findVisible(user, id)
        val target = req.status

        if (target !in (Status.transitions[dispatch.status] ?: emptySet())) {
            throw ApiException(HttpStatus.CONFLICT, "No se puede pasar de ${dispatch.status} a $target")
        }
        checkPermission(user, target)

        when (target) {
            Status.DELIVERED -> {
                if (req.photoBase64.isNullOrBlank()) {
                    throw ApiException(HttpStatus.BAD_REQUEST, "Debes adjuntar la foto del comprobante de entrega")
                }
                dispatch.deliveryPhoto = req.photoBase64
                dispatch.deliveryLat = req.latitude
                dispatch.deliveryLng = req.longitude
                dispatch.deliveredAt = Instant.now()
            }
            Status.CANCELLED -> {
                val restoreReq = StockOpRequest(
                    reference = dispatch.code,
                    items = dispatch.items.map { StockItemRequest(it.productId, it.quantity) }
                )
                inventory.restore(authHeader, restoreReq)
            }
        }
        dispatch.status = target
        dispatch.updatedAt = Instant.now()
        return repo.save(dispatch).toDto(includePhoto = true)
    }

    @Transactional
    fun delete(id: Long) {
        val dispatch = repo.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "Despacho no encontrado") }
        if (dispatch.status != Status.CANCELLED && dispatch.status != Status.DELIVERED) {
            throw ApiException(HttpStatus.CONFLICT, "Solo se pueden eliminar despachos entregados o cancelados")
        }
        repo.delete(dispatch)
    }

    /** El repartidor solo avanza a EN_RUTA/ENTREGADO; cancelar es de ventas/admin. */
    private fun checkPermission(user: AuthUser, target: String) {
        val allowed = when (user.role) {
            Role.ADMIN -> true
            Role.REPARTIDOR -> target == Status.IN_ROUTE || target == Status.DELIVERED
            Role.VENDEDOR -> target == Status.CANCELLED
            Role.BODEGUERO -> false
        }
        if (!allowed) throw ApiException(HttpStatus.FORBIDDEN, "Tu rol no puede cambiar el despacho a $target")
    }

    private fun findVisible(user: AuthUser, id: Long): DispatchEntity {
        val dispatch = repo.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "Despacho no encontrado") }
        if (user.role == Role.REPARTIDOR && dispatch.courierId != user.id) {
            throw ApiException(HttpStatus.FORBIDDEN, "Este despacho no está asignado a ti")
        }
        return dispatch
    }
}
