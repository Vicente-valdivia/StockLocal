package cl.stocklocal.app

import cl.stocklocal.app.domain.model.AdminRole
import cl.stocklocal.app.domain.model.CourierRole
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchItem
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.SalesRole
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.domain.model.WarehouseRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Reemplaza Dispatchers.Main (inexistente en pruebas JVM) por un dispatcher de pruebas. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

object Fixtures {
    fun user(role: Role = SalesRole, id: Long = 1) = User(id, "Ana Pérez", "ana@correo.cl", "912345678", role)
    fun session(role: Role = SalesRole, id: Long = 1) = Session("token-123", user(role, id))
    val admin = session(AdminRole, 1)
    val sales = session(SalesRole, 2)
    val warehouse = session(WarehouseRole, 3)
    val courier = session(CourierRole, 4)

    fun product(id: Long = 1, stock: Int = 10, min: Int = 5, price: Int = 1000) =
        Product(id, "SKU-$id", "Producto $id", "desc", "Abarrotes", price, stock, min, null)

    fun dispatch(
        id: Long = 1,
        status: DispatchStatus = DispatchStatus.PENDING,
        courierId: Long? = 4
    ) = Dispatch(
        id = id, code = "DSP-0000$id", customerName = "Cliente", customerPhone = "912345678", address = "Calle 123",
        notes = "", status = status, courierId = courierId, courierName = "Repartidor", createdByName = "Vendedor",
        total = 2000, createdAt = "2026-12-15T10:00:00Z", deliveredAt = null, deliveryPhotoBase64 = null,
        deliveryLat = null, deliveryLng = null, items = listOf(DispatchItem(1, "Producto 1", 1000, 2))
    )
}
