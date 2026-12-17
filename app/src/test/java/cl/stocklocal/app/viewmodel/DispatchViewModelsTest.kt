package cl.stocklocal.app.viewmodel

import cl.stocklocal.app.Fixtures
import cl.stocklocal.app.MainDispatcherRule
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.Courier
import cl.stocklocal.app.domain.model.DispatchDraft
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.DispatchSummary
import cl.stocklocal.app.domain.model.Indicator
import cl.stocklocal.app.domain.model.Indicators
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.repository.DispatchRepository
import cl.stocklocal.app.domain.repository.IndicatorsRepository
import cl.stocklocal.app.domain.repository.ProductRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DispatchListViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<DispatchRepository>()
    private val auth = mockk<AuthRepository>()

    private fun vm(session: cl.stocklocal.app.domain.model.Session = Fixtures.sales): DispatchListViewModel {
        every { repo.dispatches } returns flowOf(
            listOf(
                Fixtures.dispatch(1, DispatchStatus.PENDING),
                Fixtures.dispatch(2, DispatchStatus.DELIVERED),
                Fixtures.dispatch(3, DispatchStatus.PENDING)
            )
        )
        every { auth.session } returns flowOf(session)
        coEvery { repo.refresh() } returns Unit
        return DispatchListViewModel(repo, auth)
    }

    @Test fun showsEverything() = runTest { assertEquals(3, vm().state.value.visible.size) }

    @Test
    fun filterByStatus() = runTest {
        val vm = vm()
        vm.onFilterChange(DispatchStatus.PENDING)
        assertEquals(listOf(1L, 3L), vm.state.value.visible.map { it.id })
        vm.onFilterChange(DispatchStatus.CANCELLED)
        assertTrue(vm.state.value.visible.isEmpty())
        vm.onFilterChange(null)
        assertEquals(3, vm.state.value.visible.size)
    }

    @Test fun salesCanCreate() = runTest { assertTrue(vm(Fixtures.sales).state.value.canCreate) }
    @Test fun courierCannotCreate() = runTest { assertFalse(vm(Fixtures.courier).state.value.canCreate) }

    @Test
    fun refreshFailure_showsErrorButKeepsCache() = runTest {
        every { repo.dispatches } returns flowOf(listOf(Fixtures.dispatch(1)))
        every { auth.session } returns flowOf(Fixtures.sales)
        coEvery { repo.refresh() } throws NetworkException("Sin conexión")
        val vm = DispatchListViewModel(repo, auth)
        assertEquals("Sin conexión", vm.state.value.error)
        assertEquals(1, vm.state.value.visible.size)
    }
}

class DispatchFormViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val dispatches = mockk<DispatchRepository>()
    private val products = mockk<ProductRepository>()
    private val auth = mockk<AuthRepository>()
    private val rider = Courier(4, "Repartidor")

    private fun vm(id: Long? = null): DispatchFormViewModel {
        every { products.products } returns flowOf(
            listOf(Fixtures.product(1, stock = 10, price = 1000), Fixtures.product(2, stock = 3, price = 500))
        )
        coEvery { products.refresh() } returns Unit
        coEvery { auth.couriers() } returns listOf(rider)
        return DispatchFormViewModel(dispatches, products, auth, id)
    }

    private fun fillCustomer(vm: DispatchFormViewModel) {
        vm.onCustomerNameChange("Cliente Uno"); vm.onCustomerPhoneChange("912345678"); vm.onAddressChange("Av. Libertad 123")
    }

    @Test
    fun loadsProductsAndCouriers() = runTest {
        val vm = vm()
        assertEquals(2, vm.state.value.products.size)
        assertEquals(listOf(rider), vm.state.value.couriers)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun quantity_isCappedByStockAndRemovedAtZero() = runTest {
        val vm = vm()
        vm.setQuantity(2, 99)
        assertEquals(3, vm.state.value.quantities[2])
        vm.setQuantity(2, 0)
        assertNull(vm.state.value.quantities[2])
        vm.setQuantity(1, -4)
        assertTrue(vm.state.value.quantities.isEmpty())
    }

    @Test
    fun totalAndItemCountAreComputed() = runTest {
        val vm = vm()
        vm.setQuantity(1, 2); vm.setQuantity(2, 3)
        assertEquals(2 * 1000L + 3 * 500L, vm.state.value.total)
        assertEquals(5, vm.state.value.itemCount)
    }

    @Test
    fun emptyForm_showsErrorsAndNoItemsError() = runTest {
        val vm = vm()
        vm.save()
        val s = vm.state.value
        assertNotNull(s.customerNameError); assertNotNull(s.customerPhoneError)
        assertNotNull(s.addressError); assertEquals("Agrega al menos un producto", s.itemsError)
        coVerify(exactly = 0) { dispatches.create(any()) }
    }

    @Test
    fun invalidPhone_isRejected() = runTest {
        val vm = vm()
        fillCustomer(vm); vm.onCustomerPhoneChange("12"); vm.setQuantity(1, 1)
        vm.save()
        assertNotNull(vm.state.value.customerPhoneError)
    }

    @Test
    fun validForm_createsDispatchWithItems() = runTest {
        val draft = slot<DispatchDraft>()
        coEvery { dispatches.create(capture(draft)) } returns Fixtures.dispatch()
        val vm = vm()
        fillCustomer(vm); vm.onCourierChange(rider); vm.setQuantity(1, 2); vm.setQuantity(2, 1)
        vm.save()
        assertTrue(vm.state.value.saved)
        assertEquals(rider, draft.captured.courier)
        assertEquals(setOf(1L to 2, 2L to 1), draft.captured.items.map { it.productId to it.quantity }.toSet())
    }

    @Test
    fun insufficientStockFromServer_isShown() = runTest {
        coEvery { dispatches.create(any()) } throws ApiError(409, "Stock insuficiente de Producto 1: disponible 0, solicitado 2")
        val vm = vm()
        fillCustomer(vm); vm.setQuantity(1, 2)
        vm.save()
        assertFalse(vm.state.value.saved)
        assertTrue(vm.state.value.error!!.contains("Stock insuficiente"))
    }

    @Test
    fun editing_loadsCustomerDataAndUpdates() = runTest {
        every { dispatches.observe(5) } returns flowOf(Fixtures.dispatch(5))
        coEvery { dispatches.update(eq(5), any()) } returns Fixtures.dispatch(5)
        val vm = vm(5)
        assertTrue(vm.state.value.isEditing)
        assertEquals("Cliente", vm.state.value.customerName)
        assertEquals(rider, vm.state.value.courier)
        vm.save() // en edición no se exigen productos
        assertTrue(vm.state.value.saved)
    }

    @Test
    fun couriersFailure_showsError() = runTest {
        every { products.products } returns flowOf(emptyList())
        coEvery { products.refresh() } returns Unit
        coEvery { auth.couriers() } throws NetworkException("Sin conexión")
        val vm = DispatchFormViewModel(dispatches, products, auth, null)
        assertEquals("Sin conexión", vm.state.value.error)
    }
}

class DispatchDetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<DispatchRepository>()
    private val auth = mockk<AuthRepository>()

    private fun vm(
        session: cl.stocklocal.app.domain.model.Session,
        status: DispatchStatus = DispatchStatus.PENDING,
        courierId: Long? = 4
    ): DispatchDetailViewModel {
        every { auth.session } returns flowOf(session)
        coEvery { repo.loadDetail(1) } returns Fixtures.dispatch(1, status, courierId)
        return DispatchDetailViewModel(repo, auth, 1)
    }

    @Test
    fun assignedCourier_canStartRoute() = runTest {
        val s = vm(Fixtures.courier).state.value
        assertTrue(s.canStart); assertFalse(s.canDeliver); assertFalse(s.canCancel)
    }

    @Test
    fun otherCourier_hasNoActions() = runTest {
        val other = Fixtures.session(cl.stocklocal.app.domain.model.CourierRole, id = 99)
        val s = vm(other).state.value
        assertFalse(s.canStart); assertFalse(s.canDeliver)
    }

    @Test
    fun inRoute_courierCanDeliver() = runTest {
        val s = vm(Fixtures.courier, DispatchStatus.IN_ROUTE).state.value
        assertTrue(s.canDeliver); assertFalse(s.canStart)
    }

    @Test
    fun sales_canCancelAndEditPendingOnly() = runTest {
        val pending = vm(Fixtures.sales).state.value
        assertTrue(pending.canCancel); assertTrue(pending.canEdit)
        val inRoute = vm(Fixtures.sales, DispatchStatus.IN_ROUTE).state.value
        assertTrue(inRoute.canCancel); assertFalse(inRoute.canEdit)
        val delivered = vm(Fixtures.sales, DispatchStatus.DELIVERED).state.value
        assertFalse(delivered.canCancel)
    }

    @Test
    fun onlyAdminCanDelete_andOnlyFinalDispatches() = runTest {
        assertTrue(vm(Fixtures.admin, DispatchStatus.DELIVERED).state.value.canDelete)
        assertFalse(vm(Fixtures.admin, DispatchStatus.PENDING).state.value.canDelete)
        assertFalse(vm(Fixtures.sales, DispatchStatus.CANCELLED).state.value.canDelete)
    }

    @Test
    fun startRoute_changesStatus() = runTest {
        val vm = vm(Fixtures.courier)
        coEvery { repo.changeStatus(1, DispatchStatus.IN_ROUTE, null, null, null) } returns
            Fixtures.dispatch(1, DispatchStatus.IN_ROUTE)
        vm.startRoute()
        assertEquals(DispatchStatus.IN_ROUTE, vm.state.value.dispatch?.status)
        assertEquals("Despacho en ruta", vm.state.value.message)
        assertTrue(vm.state.value.canDeliver)
    }

    @Test
    fun deliveryWithoutPhoto_isBlocked() = runTest {
        val vm = vm(Fixtures.courier, DispatchStatus.IN_ROUTE)
        vm.confirmDelivery()
        assertNotNull(vm.state.value.error)
        coVerify(exactly = 0) { repo.changeStatus(any(), any(), any(), any(), any()) }
    }

    @Test
    fun deliveryWithPhotoAndLocation_isSentAndEvidenceCleared() = runTest {
        val vm = vm(Fixtures.courier, DispatchStatus.IN_ROUTE)
        coEvery { repo.changeStatus(1, DispatchStatus.DELIVERED, "FOTO", -33.45, -70.66) } returns
            Fixtures.dispatch(1, DispatchStatus.DELIVERED)
        vm.onPhotoCaptured("FOTO"); vm.onLocationCaptured(-33.45, -70.66)
        vm.confirmDelivery()
        assertEquals(DispatchStatus.DELIVERED, vm.state.value.dispatch?.status)
        assertNull(vm.state.value.pendingPhoto)
        assertNull(vm.state.value.pendingLat)
    }

    @Test
    fun deliveryWithoutLocation_isAllowed() = runTest {
        val vm = vm(Fixtures.courier, DispatchStatus.IN_ROUTE)
        coEvery { repo.changeStatus(1, DispatchStatus.DELIVERED, "FOTO", null, null) } returns
            Fixtures.dispatch(1, DispatchStatus.DELIVERED)
        vm.onPhotoCaptured("FOTO")
        vm.confirmDelivery()
        coVerify(exactly = 1) { repo.changeStatus(1, DispatchStatus.DELIVERED, "FOTO", null, null) }
    }

    @Test
    fun invalidTransition_isBlockedLocally() = runTest {
        val vm = vm(Fixtures.admin, DispatchStatus.DELIVERED)
        vm.cancel()
        assertNotNull(vm.state.value.error)
        coVerify(exactly = 0) { repo.changeStatus(any(), any(), any(), any(), any()) }
    }

    @Test
    fun cancel_updatesStatusAndMessage() = runTest {
        val vm = vm(Fixtures.sales)
        coEvery { repo.changeStatus(1, DispatchStatus.CANCELLED, null, null, null) } returns
            Fixtures.dispatch(1, DispatchStatus.CANCELLED)
        vm.cancel()
        assertEquals(DispatchStatus.CANCELLED, vm.state.value.dispatch?.status)
        assertTrue(vm.state.value.message!!.contains("stock"))
    }

    @Test
    fun serverError_isShown() = runTest {
        val vm = vm(Fixtures.courier)
        coEvery { repo.changeStatus(any(), any(), any(), any(), any()) } throws ApiError(403, "Este despacho no está asignado a ti")
        vm.startRoute()
        assertEquals("Este despacho no está asignado a ti", vm.state.value.error)
        assertFalse(vm.state.value.working)
    }

    @Test
    fun loadFailure_fallsBackToCachedCopy() = runTest {
        every { auth.session } returns flowOf(Fixtures.sales)
        coEvery { repo.loadDetail(1) } throws NetworkException("Sin conexión")
        every { repo.observe(1) } returns flowOf(Fixtures.dispatch(1))
        val vm = DispatchDetailViewModel(repo, auth, 1)
        assertNotNull(vm.state.value.dispatch)
        assertEquals("Sin conexión", vm.state.value.error)
    }

    @Test
    fun delete_flagsDeleted() = runTest {
        val vm = vm(Fixtures.admin, DispatchStatus.CANCELLED)
        coEvery { repo.delete(1) } returns Unit
        vm.delete()
        assertTrue(vm.state.value.deleted)
    }

    @Test
    fun clearMessage() = runTest {
        val vm = vm(Fixtures.courier)
        coEvery { repo.changeStatus(any(), any(), any(), any(), any()) } returns Fixtures.dispatch(1, DispatchStatus.IN_ROUTE)
        vm.startRoute(); vm.clearMessage()
        assertNull(vm.state.value.message)
    }
}

class DashboardViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val auth = mockk<AuthRepository>()
    private val products = mockk<ProductRepository>()
    private val dispatches = mockk<DispatchRepository>()
    private val indicators = mockk<IndicatorsRepository>()

    private fun vm(session: cl.stocklocal.app.domain.model.Session = Fixtures.warehouse): DashboardViewModel {
        every { auth.session } returns flowOf(session)
        every { products.products } returns flowOf(
            listOf(Fixtures.product(1, stock = 1, min = 5), Fixtures.product(2, stock = 50, min = 5))
        )
        coEvery { products.refresh() } returns Unit
        coEvery { dispatches.summary() } returns DispatchSummary(2, 1, 5, 0, 120_000)
        coEvery { indicators.fetch() } returns Indicators(Indicator("Dólar", 950.5), Indicator("UF", 39000.0), null)
        return DashboardViewModel(auth, products, dispatches, indicators)
    }

    @Test
    fun loadsSummaryLowStockAndIndicators() = runTest {
        val s = vm().state.value
        assertEquals(2, s.summary?.pending)
        assertEquals(1, s.lowStock.size)
        assertNotNull(s.indicators)
        assertEquals("Ana Pérez", s.user?.name)
        assertTrue(s.canViewProducts)
    }

    @Test
    fun courier_doesNotRefreshProducts() = runTest {
        vm(Fixtures.courier)
        coVerify(exactly = 0) { products.refresh() }
    }

    @Test
    fun indicatorsFailure_doesNotBreakTheRestOfTheDashboard() = runTest {
        every { auth.session } returns flowOf(Fixtures.sales)
        every { products.products } returns flowOf(emptyList())
        coEvery { products.refresh() } returns Unit
        coEvery { dispatches.summary() } returns DispatchSummary(1, 0, 0, 0, 0)
        coEvery { indicators.fetch() } throws NetworkException("Sin conexión")
        val vm = DashboardViewModel(auth, products, dispatches, indicators)
        assertEquals("Sin conexión", vm.state.value.indicatorsError)
        assertNull(vm.state.value.indicators)
        assertEquals(1, vm.state.value.summary?.pending)
        assertNull(vm.state.value.error)
    }

    @Test
    fun summaryFailure_showsError() = runTest {
        every { auth.session } returns flowOf(Fixtures.sales)
        every { products.products } returns flowOf(emptyList())
        coEvery { products.refresh() } returns Unit
        coEvery { dispatches.summary() } throws ApiError(500, "El servidor tuvo un problema")
        coEvery { indicators.fetch() } returns Indicators(null, null, null)
        val vm = DashboardViewModel(auth, products, dispatches, indicators)
        assertEquals("El servidor tuvo un problema", vm.state.value.error)
    }
}
