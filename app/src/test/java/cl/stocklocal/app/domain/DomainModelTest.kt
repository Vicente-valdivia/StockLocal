package cl.stocklocal.app.domain

import cl.stocklocal.app.domain.model.Adjustment
import cl.stocklocal.app.domain.model.AdminRole
import cl.stocklocal.app.domain.model.CourierRole
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchItem
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.Entry
import cl.stocklocal.app.domain.model.Exit
import cl.stocklocal.app.domain.model.InsufficientStockException
import cl.stocklocal.app.domain.model.InvalidTransitionException
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.SalesRole
import cl.stocklocal.app.domain.model.UnknownRoleException
import cl.stocklocal.app.domain.model.ValidationException
import cl.stocklocal.app.domain.model.WarehouseRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RoleTest {
    @Test fun fourRolesExist() = assertEquals(4, Role.all.size)

    @Test
    fun admin_hasEveryPermission() {
        Permission.entries.forEach { assertTrue("Admin sin $it", AdminRole.can(it)) }
    }

    @Test
    fun warehouse_managesProductsButCannotDispatch() {
        assertTrue(WarehouseRole.can(Permission.MANAGE_PRODUCTS))
        assertTrue(WarehouseRole.can(Permission.MOVE_STOCK))
        assertFalse(WarehouseRole.can(Permission.CREATE_DISPATCHES))
        assertFalse(WarehouseRole.can(Permission.MANAGE_USERS))
        assertFalse(WarehouseRole.can(Permission.DELETE_PRODUCTS))
    }

    @Test
    fun sales_createsDispatchesButCannotChangeStock() {
        assertTrue(SalesRole.can(Permission.CREATE_DISPATCHES))
        assertTrue(SalesRole.can(Permission.CANCEL_DISPATCHES))
        assertTrue(SalesRole.can(Permission.VIEW_PRODUCTS))
        assertFalse(SalesRole.can(Permission.MOVE_STOCK))
        assertFalse(SalesRole.can(Permission.MANAGE_PRODUCTS))
    }

    @Test
    fun courier_onlyDeliversAndViewsDispatches() {
        assertTrue(CourierRole.can(Permission.DELIVER_DISPATCHES))
        assertTrue(CourierRole.can(Permission.VIEW_DISPATCHES))
        assertFalse(CourierRole.can(Permission.VIEW_PRODUCTS))
        assertFalse(CourierRole.can(Permission.CREATE_DISPATCHES))
    }

    @Test
    fun polymorphism_sameCallDifferentResultPerRole() {
        val roles: List<Role> = listOf(AdminRole, WarehouseRole, SalesRole, CourierRole)
        val canManageUsers = roles.map { it.can(Permission.MANAGE_USERS) }
        assertEquals(listOf(true, false, false, false), canManageUsers)
    }

    @Test fun descriptions_areOverriddenPerRole() {
        assertEquals(4, Role.all.map { it.description() }.toSet().size)
    }

    @Test fun fromCode_isCaseInsensitiveAndTrims() = assertSame(SalesRole, Role.fromCode(" vendedor "))
    @Test fun fromCode_allCodes() = Role.all.forEach { assertSame(it, Role.fromCode(it.code)) }

    @Test
    fun fromCode_unknownThrows() {
        try {
            Role.fromCode("GERENTE")
            fail("Debía lanzar UnknownRoleException")
        } catch (e: UnknownRoleException) {
            assertTrue(e.message!!.contains("GERENTE"))
        }
    }

    @Test fun equality_basedOnCode() {
        assertEquals(AdminRole, Role.fromCode("ADMIN"))
        assertNotEquals(AdminRole, SalesRole)
        assertEquals("ADMIN", AdminRole.toString())
        assertEquals(AdminRole.hashCode(), Role.fromCode("admin").hashCode())
    }
}

class MovementTypeTest {
    @Test fun entry_adds() = assertEquals(15, Entry.execute(10, 5))
    @Test fun exit_subtracts() = assertEquals(4, Exit.execute(10, 6))
    @Test fun exit_allStock() = assertEquals(0, Exit.execute(10, 10))
    @Test fun adjustment_setsAbsoluteStock() = assertEquals(3, Adjustment.execute(10, 3))
    @Test fun adjustment_canSetZero() = assertEquals(0, Adjustment.execute(10, 0))

    @Test
    fun exit_moreThanAvailable_throwsWithDetails() {
        try {
            Exit.execute(5, 8, "Arroz")
            fail("Debía lanzar InsufficientStockException")
        } catch (e: InsufficientStockException) {
            assertEquals(5, e.available)
            assertEquals(8, e.requested)
            assertEquals("Arroz", e.product)
            assertTrue(e.message!!.contains("Arroz"))
        }
    }

    @Test
    fun insufficientStock_messageWithoutProduct() {
        val e = InsufficientStockException("", 1, 2)
        assertEquals("Stock insuficiente: disponible 1, solicitado 2", e.message)
    }

    @Test(expected = ValidationException::class)
    fun entry_zeroQuantity_rejected() {
        Entry.execute(10, 0)
    }

    @Test(expected = ValidationException::class)
    fun exit_zeroQuantity_rejected() {
        Exit.execute(10, 0)
    }

    @Test(expected = ValidationException::class)
    fun negativeQuantity_rejectedByEveryType() {
        MovementType.all.forEach { it.validate(-1) }
    }

    @Test fun fromCode_allTypes() = MovementType.all.forEach { assertSame(it, MovementType.fromCode(it.code.lowercase())) }

    @Test(expected = ValidationException::class)
    fun fromCode_unknown() {
        MovementType.fromCode("TRASPASO")
    }

    @Test fun codesAndLabels() {
        assertEquals(listOf("ENTRADA", "SALIDA", "AJUSTE"), MovementType.all.map { it.code })
        assertEquals(listOf("Entrada", "Salida", "Ajuste"), MovementType.all.map { it.label })
    }
}

class DispatchStatusTest {
    @Test fun pending_canGoToInRouteOrCancelled() {
        assertTrue(DispatchStatus.PENDING.canMoveTo(DispatchStatus.IN_ROUTE))
        assertTrue(DispatchStatus.PENDING.canMoveTo(DispatchStatus.CANCELLED))
        assertFalse(DispatchStatus.PENDING.canMoveTo(DispatchStatus.DELIVERED))
    }

    @Test fun inRoute_canGoToDeliveredOrCancelled() {
        assertTrue(DispatchStatus.IN_ROUTE.canMoveTo(DispatchStatus.DELIVERED))
        assertTrue(DispatchStatus.IN_ROUTE.canMoveTo(DispatchStatus.CANCELLED))
        assertFalse(DispatchStatus.IN_ROUTE.canMoveTo(DispatchStatus.PENDING))
    }

    @Test fun finalStates_areTerminal() {
        DispatchStatus.entries.forEach {
            assertFalse(DispatchStatus.DELIVERED.canMoveTo(it))
            assertFalse(DispatchStatus.CANCELLED.canMoveTo(it))
        }
        assertTrue(DispatchStatus.DELIVERED.isFinal)
        assertTrue(DispatchStatus.CANCELLED.isFinal)
        assertFalse(DispatchStatus.PENDING.isFinal)
    }

    @Test(expected = InvalidTransitionException::class)
    fun requireMoveTo_invalidThrows() {
        DispatchStatus.DELIVERED.requireMoveTo(DispatchStatus.PENDING)
    }

    @Test fun requireMoveTo_validDoesNotThrow() = DispatchStatus.PENDING.requireMoveTo(DispatchStatus.IN_ROUTE)

    @Test fun fromCode() {
        assertEquals(DispatchStatus.IN_ROUTE, DispatchStatus.fromCode("en_ruta"))
        assertEquals(DispatchStatus.PENDING, DispatchStatus.fromCode("???"))
    }

    @Test fun invalidTransition_message() {
        val e = InvalidTransitionException(DispatchStatus.DELIVERED, DispatchStatus.PENDING)
        assertEquals("No se puede pasar un despacho de Entregado a Pendiente", e.message)
    }
}

class ModelsTest {
    private fun product(stock: Int, min: Int) =
        Product(1, "SKU-1", "Arroz", "", "Abarrotes", 1000, stock, min, null)

    @Test fun product_lowStockWhenAtOrBelowMinimum() {
        assertTrue(product(5, 5).isLowStock)
        assertTrue(product(2, 5).isLowStock)
        assertFalse(product(6, 5).isLowStock)
    }

    @Test fun product_outOfStock() {
        assertTrue(product(0, 5).isOutOfStock)
        assertFalse(product(1, 5).isOutOfStock)
    }

    @Test fun dispatchItem_subtotalUsesLong() {
        assertEquals(3_000_000_000L, DispatchItem(1, "X", 1_000_000, 3000).subtotal)
    }

    @Test fun dispatch_itemCountAndLocation() {
        val d = Dispatch(
            1, "DSP-00001", "Ana", "912345678", "Calle 1", "", DispatchStatus.PENDING, null, null, "Vendedor",
            0, "2026-12-15T10:00:00Z", null, null, null, null,
            listOf(DispatchItem(1, "A", 100, 2), DispatchItem(2, "B", 50, 3))
        )
        assertEquals(5, d.itemCount)
        assertFalse(d.hasLocation)
        assertTrue(d.copy(deliveryLat = -33.4, deliveryLng = -70.6).hasLocation)
    }
}
