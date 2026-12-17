package cl.stocklocal.app.viewmodel

import cl.stocklocal.app.Fixtures
import cl.stocklocal.app.MainDispatcherRule
import cl.stocklocal.app.domain.model.Adjustment
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.Entry
import cl.stocklocal.app.domain.model.Exit
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.model.ProductDraft
import cl.stocklocal.app.domain.repository.AuthRepository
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

class ProductsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val products = mockk<ProductRepository>()
    private val auth = mockk<AuthRepository>()

    private val arroz = Fixtures.product(1, stock = 2, min = 5).copy(name = "Arroz", category = "Abarrotes")
    private val cola = Fixtures.product(2, stock = 30, min = 5).copy(name = "Bebida cola", category = "Bebidas")

    private fun vm(session: cl.stocklocal.app.domain.model.Session = Fixtures.warehouse): ProductsViewModel {
        every { products.products } returns flowOf(listOf(arroz, cola))
        every { auth.session } returns flowOf(session)
        coEvery { products.refresh() } returns Unit
        return ProductsViewModel(products, auth)
    }

    @Test fun showsAllProducts() = runTest { assertEquals(2, vm().state.value.visible.size) }

    @Test
    fun searchFiltersByNameSkuAndCategory() = runTest {
        val vm = vm()
        vm.onQueryChange("arroz"); assertEquals(listOf(1L), vm.state.value.visible.map { it.id })
        vm.onQueryChange("bebidas"); assertEquals(listOf(2L), vm.state.value.visible.map { it.id })
        vm.onQueryChange("SKU-2"); assertEquals(listOf(2L), vm.state.value.visible.map { it.id })
        vm.onQueryChange("zzz"); assertTrue(vm.state.value.visible.isEmpty())
    }

    @Test
    fun lowStockFilter() = runTest {
        val vm = vm()
        vm.onLowStockToggle(true)
        assertEquals(listOf(1L), vm.state.value.visible.map { it.id })
    }

    @Test fun warehouseCanManage() = runTest { assertTrue(vm(Fixtures.warehouse).state.value.canManage) }
    @Test fun salesCannotManage() = runTest { assertFalse(vm(Fixtures.sales).state.value.canManage) }

    @Test
    fun refreshFailure_keepsCachedListAndShowsError() = runTest {
        every { products.products } returns flowOf(listOf(arroz))
        every { auth.session } returns flowOf(Fixtures.sales)
        coEvery { products.refresh() } throws NetworkException("Sin conexión")
        val vm = ProductsViewModel(products, auth)
        assertEquals("Sin conexión", vm.state.value.error)
        assertEquals(1, vm.state.value.visible.size)
        assertFalse(vm.state.value.loading)
    }
}

class ProductFormViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<ProductRepository>()

    private fun fillValid(vm: ProductFormViewModel) {
        vm.onSkuChange("ABR-100"); vm.onNameChange("Fideos"); vm.onCategoryChange("Abarrotes")
        vm.onPriceChange("1290"); vm.onStockChange("20"); vm.onMinStockChange("5")
    }

    @Test
    fun emptyForm_showsErrorsOnEveryField() = runTest {
        val vm = ProductFormViewModel(repo, null)
        vm.save()
        val s = vm.state.value
        assertNotNull(s.skuError); assertNotNull(s.nameError); assertNotNull(s.categoryError)
        assertNotNull(s.priceError); assertNotNull(s.stockError); assertNotNull(s.minStockError)
        coVerify(exactly = 0) { repo.create(any()) }
    }

    @Test
    fun numericFields_dropNonDigits() = runTest {
        val vm = ProductFormViewModel(repo, null)
        vm.onPriceChange("12a.5"); vm.onStockChange("1-0"); vm.onMinStockChange("x3")
        assertEquals("125", vm.state.value.price)
        assertEquals("10", vm.state.value.stock)
        assertEquals("3", vm.state.value.minStock)
    }

    @Test
    fun create_sendsDraftAndFlagsSaved() = runTest {
        val draft = slot<ProductDraft>()
        coEvery { repo.create(capture(draft)) } returns Fixtures.product()
        val vm = ProductFormViewModel(repo, null)
        fillValid(vm)
        vm.onPhotoChange("BASE64")
        vm.save()
        assertTrue(vm.state.value.saved)
        assertEquals(1290, draft.captured.price)
        assertEquals(20, draft.captured.stock)
        assertEquals("BASE64", draft.captured.photoBase64)
    }

    @Test
    fun create_duplicatedSku_showsServerError() = runTest {
        coEvery { repo.create(any()) } throws ApiError(409, "Ya existe un producto con el SKU ABR-100")
        val vm = ProductFormViewModel(repo, null)
        fillValid(vm)
        vm.save()
        assertFalse(vm.state.value.saved)
        assertEquals("Ya existe un producto con el SKU ABR-100", vm.state.value.error)
    }

    @Test
    fun edit_loadsExistingAndSkipsStockValidation() = runTest {
        coEvery { repo.observe(7) } returns flowOf(Fixtures.product(7, stock = 12))
        coEvery { repo.update(eq(7), any()) } returns Fixtures.product(7)
        val vm = ProductFormViewModel(repo, 7)
        assertTrue(vm.state.value.isEditing)
        assertEquals("SKU-7", vm.state.value.sku)
        assertEquals("12", vm.state.value.stock)
        vm.onStockChange("") // en edición el stock no se valida
        vm.save()
        assertTrue(vm.state.value.saved)
        coVerify { repo.update(eq(7), match { it.stock == 0 }) }
    }

    @Test
    fun edit_productNotFound() = runTest {
        coEvery { repo.observe(9) } returns flowOf(null)
        val vm = ProductFormViewModel(repo, 9)
        assertEquals("No se encontró el producto", vm.state.value.error)
        assertFalse(vm.state.value.loadingInitial)
    }
}

class ProductDetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<ProductRepository>()
    private val auth = mockk<AuthRepository>()

    private fun vm(
        session: cl.stocklocal.app.domain.model.Session = Fixtures.warehouse,
        stock: Int = 10
    ): ProductDetailViewModel {
        every { repo.observe(1) } returns flowOf(Fixtures.product(1, stock = stock))
        every { auth.session } returns flowOf(session)
        coEvery { repo.movements(1) } returns emptyList()
        return ProductDetailViewModel(repo, auth, 1)
    }

    @Test
    fun warehouse_canMoveAndManageButNotDelete() = runTest {
        val s = vm(Fixtures.warehouse).state.value
        assertTrue(s.canMove); assertTrue(s.canManage); assertFalse(s.canDelete)
    }

    @Test fun admin_canDelete() = runTest { assertTrue(vm(Fixtures.admin).state.value.canDelete) }

    @Test
    fun sales_cannotMoveStockAndDoesNotLoadHistory() = runTest {
        val vm = vm(Fixtures.sales)
        assertFalse(vm.state.value.canMove)
        coVerify(exactly = 0) { repo.movements(any()) }
    }

    @Test
    fun exitMoreThanStock_isRejectedLocally() = runTest {
        val vm = vm(stock = 3)
        vm.onTypeChange(Exit); vm.onQuantityChange("8")
        vm.registerMovement()
        assertNotNull(vm.state.value.quantityError)
        assertTrue(vm.state.value.quantityError!!.contains("Stock insuficiente"))
        coVerify(exactly = 0) { repo.registerMovement(any(), any(), any(), any()) }
    }

    @Test
    fun emptyQuantity_isRejected() = runTest {
        val vm = vm()
        vm.registerMovement()
        assertNotNull(vm.state.value.quantityError)
    }

    @Test
    fun entryZero_isRejectedByDomainRule() = runTest {
        val vm = vm()
        vm.onTypeChange(Entry); vm.onQuantityChange("0")
        vm.registerMovement()
        assertEquals("La cantidad debe ser mayor a cero", vm.state.value.quantityError)
    }

    @Test
    fun validEntry_registersAndClearsForm() = runTest {
        coEvery { repo.registerMovement(1, Entry, 5, "compra") } returns Fixtures.product(1, stock = 15)
        val vm = vm()
        vm.onTypeChange(Entry); vm.onQuantityChange("5"); vm.onNoteChange("compra")
        vm.registerMovement()
        coVerify(exactly = 1) { repo.registerMovement(1, Entry, 5, "compra") }
        assertEquals("", vm.state.value.quantity)
        assertTrue(vm.state.value.message!!.contains("15"))
    }

    @Test
    fun adjustment_toZeroIsAllowed() = runTest {
        coEvery { repo.registerMovement(1, Adjustment, 0, "") } returns Fixtures.product(1, stock = 0)
        val vm = vm()
        vm.onTypeChange(Adjustment); vm.onQuantityChange("0")
        vm.registerMovement()
        coVerify(exactly = 1) { repo.registerMovement(1, Adjustment, 0, "") }
    }

    @Test
    fun serverRejection_isShown() = runTest {
        coEvery { repo.registerMovement(any(), any(), any(), any()) } throws ApiError(409, "Stock insuficiente")
        val vm = vm()
        vm.onTypeChange(Exit); vm.onQuantityChange("2")
        vm.registerMovement()
        assertEquals("Stock insuficiente", vm.state.value.error)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun delete_flagsDeleted() = runTest {
        coEvery { repo.delete(1) } returns Unit
        val vm = vm(Fixtures.admin)
        vm.delete()
        assertTrue(vm.state.value.deleted)
    }

    @Test
    fun delete_failureShowsError() = runTest {
        coEvery { repo.delete(1) } throws ApiError(403, "Sin permiso")
        val vm = vm(Fixtures.admin)
        vm.delete()
        assertFalse(vm.state.value.deleted)
        assertEquals("Sin permiso", vm.state.value.error)
    }

    @Test
    fun clearMessage() = runTest {
        coEvery { repo.registerMovement(any(), any(), any(), any()) } returns Fixtures.product(1, stock = 11)
        val vm = vm()
        vm.onTypeChange(Entry); vm.onQuantityChange("1")
        vm.registerMovement()
        vm.clearMessage()
        assertNull(vm.state.value.message)
    }
}
