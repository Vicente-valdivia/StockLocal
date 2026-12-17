package cl.stocklocal.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.stocklocal.app.domain.model.AppException
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.ProductDraft
import cl.stocklocal.app.domain.model.StockMovement
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.repository.ProductRepository
import cl.stocklocal.app.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- Listado
data class ProductsUiState(
    val all: List<Product> = emptyList(),
    val query: String = "",
    val onlyLowStock: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val canManage: Boolean = false
) {
    /** Lista filtrada por búsqueda y por "stock bajo". Se calcula en el estado, no en la UI. */
    val visible: List<Product>
        get() = all.filter { p ->
            (!onlyLowStock || p.isLowStock) &&
                (query.isBlank() ||
                    p.name.contains(query.trim(), ignoreCase = true) ||
                    p.sku.contains(query.trim(), ignoreCase = true) ||
                    p.category.contains(query.trim(), ignoreCase = true))
        }
}

class ProductsViewModel(
    private val products: ProductRepository,
    private val auth: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ProductsUiState())
    val state: StateFlow<ProductsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            products.products.collect { list -> _state.update { it.copy(all = list) } }
        }
        viewModelScope.launch {
            auth.session.collect { s ->
                _state.update { it.copy(canManage = s?.user?.role?.can(Permission.MANAGE_PRODUCTS) == true) }
            }
        }
        refresh()
    }

    fun onQueryChange(value: String) = _state.update { it.copy(query = value) }
    fun onLowStockToggle(value: Boolean) = _state.update { it.copy(onlyLowStock = value) }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { products.refresh() }
                .onFailure { e ->
                    // Sin red se sigue mostrando la caché local; solo se avisa.
                    _state.update { it.copy(error = e.userMessage()) }
                }
            _state.update { it.copy(loading = false) }
        }
    }
}

// ---------------------------------------------------------------- Formulario crear / editar
data class ProductFormUiState(
    val isEditing: Boolean = false,
    val loadingInitial: Boolean = false,
    val sku: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val price: String = "",
    val stock: String = "",
    val minStock: String = "",
    val photoBase64: String? = null,
    val skuError: String? = null,
    val nameError: String? = null,
    val descriptionError: String? = null,
    val categoryError: String? = null,
    val priceError: String? = null,
    val stockError: String? = null,
    val minStockError: String? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
)

class ProductFormViewModel(
    private val repo: ProductRepository,
    private val productId: Long?
) : ViewModel() {
    private val _state = MutableStateFlow(ProductFormUiState(isEditing = productId != null, loadingInitial = productId != null))
    val state: StateFlow<ProductFormUiState> = _state.asStateFlow()

    init {
        if (productId != null) {
            viewModelScope.launch {
                val p = repo.observe(productId).first()
                _state.update {
                    if (p == null) it.copy(loadingInitial = false, error = "No se encontró el producto")
                    else it.copy(
                        loadingInitial = false, sku = p.sku, name = p.name, description = p.description,
                        category = p.category, price = p.price.toString(), stock = p.stock.toString(),
                        minStock = p.minStock.toString(), photoBase64 = p.photoBase64
                    )
                }
            }
        }
    }

    fun onSkuChange(v: String) = _state.update { it.copy(sku = v, skuError = null, error = null) }
    fun onNameChange(v: String) = _state.update { it.copy(name = v, nameError = null, error = null) }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v, descriptionError = null, error = null) }
    fun onCategoryChange(v: String) = _state.update { it.copy(category = v, categoryError = null, error = null) }
    fun onPriceChange(v: String) = _state.update { it.copy(price = v.filter(Char::isDigit), priceError = null, error = null) }
    fun onStockChange(v: String) = _state.update { it.copy(stock = v.filter(Char::isDigit), stockError = null, error = null) }
    fun onMinStockChange(v: String) = _state.update { it.copy(minStock = v.filter(Char::isDigit), minStockError = null, error = null) }
    fun onPhotoChange(base64: String?) = _state.update { it.copy(photoBase64 = base64) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val skuError = Validators.sku(s.sku)
        val nameError = Validators.productName(s.name)
        val descError = Validators.maxLength(s.description, 500)
        val categoryError = Validators.required(s.category, "La categoría")
        val priceError = Validators.nonNegativeInt(s.price, "El precio")
        // En edición el stock no se toca aquí: se modifica con movimientos (queda auditado).
        val stockError = if (s.isEditing) null else Validators.nonNegativeInt(s.stock, "El stock", 1_000_000)
        val minError = Validators.nonNegativeInt(s.minStock, "El stock mínimo", 1_000_000)
        if (!Validators.allValid(skuError, nameError, descError, categoryError, priceError, stockError, minError)) {
            _state.update {
                it.copy(
                    skuError = skuError, nameError = nameError, descriptionError = descError,
                    categoryError = categoryError, priceError = priceError, stockError = stockError, minStockError = minError
                )
            }
            return
        }
        val draft = ProductDraft(
            sku = s.sku, name = s.name, description = s.description, category = s.category,
            price = s.price.toInt(), stock = if (s.isEditing) 0 else s.stock.toInt(),
            minStock = s.minStock.toInt(), photoBase64 = s.photoBase64
        )
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            runCatchingApp { if (productId == null) repo.create(draft) else repo.update(productId, draft) }
                .onSuccess { _state.update { it.copy(saved = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(saving = false) }
        }
    }
}

// ---------------------------------------------------------------- Detalle + movimientos de stock
data class ProductDetailUiState(
    val product: Product? = null,
    val movements: List<StockMovement> = emptyList(),
    val canMove: Boolean = false,
    val canManage: Boolean = false,
    val canDelete: Boolean = false,
    val loadingMovements: Boolean = false,
    // formulario de movimiento
    val movementType: MovementType = MovementType.all.first(),
    val quantity: String = "",
    val note: String = "",
    val quantityError: String? = null,
    val noteError: String? = null,
    val saving: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val deleted: Boolean = false
)

class ProductDetailViewModel(
    private val repo: ProductRepository,
    private val auth: AuthRepository,
    private val productId: Long
) : ViewModel() {
    private val _state = MutableStateFlow(ProductDetailUiState())
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observe(productId).collect { p -> _state.update { it.copy(product = p) } }
        }
        viewModelScope.launch {
            auth.session.collect { s ->
                val role = s?.user?.role
                _state.update {
                    it.copy(
                        canMove = role?.can(Permission.MOVE_STOCK) == true,
                        canManage = role?.can(Permission.MANAGE_PRODUCTS) == true,
                        canDelete = role?.can(Permission.DELETE_PRODUCTS) == true
                    )
                }
            }
        }
        loadMovements()
    }

    fun loadMovements() {
        viewModelScope.launch {
            // El historial solo lo ven quienes pueden mover stock (el servidor también lo exige).
            val canMove = auth.session.first()?.user?.role?.can(Permission.MOVE_STOCK) == true
            if (!canMove) return@launch
            _state.update { it.copy(loadingMovements = true) }
            runCatchingApp { repo.movements(productId) }
                .onSuccess { list -> _state.update { it.copy(movements = list) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loadingMovements = false) }
        }
    }

    fun onTypeChange(type: MovementType) = _state.update { it.copy(movementType = type, quantityError = null, error = null) }
    fun onQuantityChange(v: String) = _state.update { it.copy(quantity = v.filter(Char::isDigit), quantityError = null, error = null) }
    fun onNoteChange(v: String) = _state.update { it.copy(note = v, noteError = null) }

    /** Valida en el cliente con la misma regla de dominio que el servidor (polimorfismo de [MovementType]). */
    fun registerMovement() {
        val s = _state.value
        val product = s.product ?: return
        if (s.saving) return
        val qtyError = Validators.nonNegativeInt(s.quantity, "La cantidad", 1_000_000)
        val noteError = Validators.maxLength(s.note, 200)
        if (qtyError != null || noteError != null) {
            _state.update { it.copy(quantityError = qtyError, noteError = noteError) }
            return
        }
        val quantity = s.quantity.toInt()
        try {
            s.movementType.execute(product.stock, quantity, product.name)
        } catch (e: AppException) {
            _state.update { it.copy(quantityError = e.message) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            runCatchingApp { repo.registerMovement(productId, s.movementType, quantity, s.note) }
                .onSuccess { updated ->
                    _state.update {
                        it.copy(quantity = "", note = "", message = "Stock actualizado: ${updated.stock} unidades")
                    }
                    loadMovements()
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(saving = false) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            runCatchingApp { repo.delete(productId) }
                .onSuccess { _state.update { it.copy(deleted = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
