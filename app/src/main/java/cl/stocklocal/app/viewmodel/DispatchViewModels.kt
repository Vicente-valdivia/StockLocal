package cl.stocklocal.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.stocklocal.app.domain.model.AppException
import cl.stocklocal.app.domain.model.Courier
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchDraft
import cl.stocklocal.app.domain.model.DispatchItemDraft
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.repository.DispatchRepository
import cl.stocklocal.app.domain.repository.ProductRepository
import cl.stocklocal.app.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- Listado
data class DispatchListUiState(
    val all: List<Dispatch> = emptyList(),
    val filter: DispatchStatus? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val canCreate: Boolean = false
) {
    val visible: List<Dispatch> get() = if (filter == null) all else all.filter { it.status == filter }
}

class DispatchListViewModel(
    private val dispatches: DispatchRepository,
    private val auth: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DispatchListUiState())
    val state: StateFlow<DispatchListUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            dispatches.dispatches.collect { list -> _state.update { it.copy(all = list) } }
        }
        viewModelScope.launch {
            auth.session.collect { s ->
                _state.update { it.copy(canCreate = s?.user?.role?.can(Permission.CREATE_DISPATCHES) == true) }
            }
        }
        refresh()
    }

    fun onFilterChange(status: DispatchStatus?) = _state.update { it.copy(filter = status) }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { dispatches.refresh() }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }
}

// ---------------------------------------------------------------- Formulario crear / editar
data class DispatchFormUiState(
    val isEditing: Boolean = false,
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    val notes: String = "",
    val courier: Courier? = null,
    val couriers: List<Courier> = emptyList(),
    val products: List<Product> = emptyList(),
    /** productId -> cantidad elegida */
    val quantities: Map<Long, Int> = emptyMap(),
    val customerNameError: String? = null,
    val customerPhoneError: String? = null,
    val addressError: String? = null,
    val notesError: String? = null,
    val itemsError: String? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
) {
    val total: Long
        get() = quantities.entries.sumOf { (id, qty) ->
            (products.firstOrNull { it.id == id }?.price ?: 0).toLong() * qty
        }

    val itemCount: Int get() = quantities.values.sum()
}

class DispatchFormViewModel(
    private val dispatches: DispatchRepository,
    private val products: ProductRepository,
    private val auth: AuthRepository,
    private val dispatchId: Long?
) : ViewModel() {
    private val _state = MutableStateFlow(DispatchFormUiState(isEditing = dispatchId != null, loading = true))
    val state: StateFlow<DispatchFormUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            products.products.collect { list -> _state.update { it.copy(products = list) } }
        }
        viewModelScope.launch {
            runCatchingApp { products.refresh() }
            runCatchingApp { auth.couriers() }
                .onSuccess { list -> _state.update { it.copy(couriers = list) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            if (dispatchId != null) {
                val d = dispatches.observe(dispatchId).first()
                if (d != null) {
                    _state.update {
                        it.copy(
                            customerName = d.customerName, customerPhone = d.customerPhone, address = d.address,
                            notes = d.notes,
                            courier = it.couriers.firstOrNull { c -> c.id == d.courierId }
                                ?: d.courierId?.let { id -> Courier(id, d.courierName.orEmpty()) }
                        )
                    }
                }
            }
            _state.update { it.copy(loading = false) }
        }
    }

    fun onCustomerNameChange(v: String) = _state.update { it.copy(customerName = v, customerNameError = null, error = null) }
    fun onCustomerPhoneChange(v: String) = _state.update { it.copy(customerPhone = v, customerPhoneError = null, error = null) }
    fun onAddressChange(v: String) = _state.update { it.copy(address = v, addressError = null, error = null) }
    fun onNotesChange(v: String) = _state.update { it.copy(notes = v, notesError = null) }
    fun onCourierChange(c: Courier?) = _state.update { it.copy(courier = c) }

    /** Cambia la cantidad de un producto. Nunca supera el stock disponible; en 0 se quita del pedido. */
    fun setQuantity(productId: Long, quantity: Int) {
        _state.update { st ->
            val max = st.products.firstOrNull { it.id == productId }?.stock ?: 0
            val q = quantity.coerceIn(0, max)
            val map = st.quantities.toMutableMap()
            if (q == 0) map.remove(productId) else map[productId] = q
            st.copy(quantities = map, itemsError = null, error = null)
        }
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val nameError = Validators.required(s.customerName, "El nombre del cliente")
        val phoneError = Validators.phone(s.customerPhone)
        val addressError = Validators.address(s.address)
        val notesError = Validators.maxLength(s.notes, 300)
        val itemsError = if (!s.isEditing && s.quantities.isEmpty()) "Agrega al menos un producto" else null
        if (!Validators.allValid(nameError, phoneError, addressError, notesError, itemsError)) {
            _state.update {
                it.copy(
                    customerNameError = nameError, customerPhoneError = phoneError, addressError = addressError,
                    notesError = notesError, itemsError = itemsError
                )
            }
            return
        }
        val draft = DispatchDraft(
            customerName = s.customerName, customerPhone = s.customerPhone, address = s.address, notes = s.notes,
            courier = s.courier, items = s.quantities.map { (id, q) -> DispatchItemDraft(id, q) }
        )
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            runCatchingApp { if (dispatchId == null) dispatches.create(draft) else dispatches.update(dispatchId, draft) }
                .onSuccess { _state.update { it.copy(saved = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(saving = false) }
        }
    }
}

// ---------------------------------------------------------------- Detalle / seguimiento / entrega
data class DispatchDetailUiState(
    val dispatch: Dispatch? = null,
    val loading: Boolean = true,
    val canStart: Boolean = false,
    val canDeliver: Boolean = false,
    val canCancel: Boolean = false,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false,
    // evidencia de entrega capturada con los recursos nativos
    val pendingPhoto: String? = null,
    val pendingLat: Double? = null,
    val pendingLng: Double? = null,
    val working: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val deleted: Boolean = false
)

class DispatchDetailViewModel(
    private val repo: DispatchRepository,
    private val auth: AuthRepository,
    private val dispatchId: Long
) : ViewModel() {
    private val _state = MutableStateFlow(DispatchDetailUiState())
    val state: StateFlow<DispatchDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { repo.loadDetail(dispatchId) }
                .onSuccess { d -> applyDispatch(d) }
                .onFailure { e ->
                    // Sin red: se muestra lo último guardado en Room (sin la foto del comprobante).
                    val cached = repo.observe(dispatchId).first()
                    if (cached != null) applyDispatch(cached)
                    _state.update { it.copy(error = e.userMessage()) }
                }
            _state.update { it.copy(loading = false) }
        }
    }

    private suspend fun applyDispatch(d: Dispatch) {
        val user = auth.session.first()?.user
        val role = user?.role
        val isMine = user != null && d.courierId == user.id
        val status = d.status
        _state.update {
            it.copy(
                dispatch = d,
                canStart = role?.can(Permission.DELIVER_DISPATCHES) == true &&
                    (isMine || role == cl.stocklocal.app.domain.model.AdminRole) && status.canMoveTo(DispatchStatus.IN_ROUTE),
                canDeliver = role?.can(Permission.DELIVER_DISPATCHES) == true &&
                    (isMine || role == cl.stocklocal.app.domain.model.AdminRole) && status.canMoveTo(DispatchStatus.DELIVERED),
                canCancel = role?.can(Permission.CANCEL_DISPATCHES) == true && status.canMoveTo(DispatchStatus.CANCELLED),
                canEdit = role?.can(Permission.CREATE_DISPATCHES) == true && status == DispatchStatus.PENDING,
                canDelete = role?.can(Permission.DELETE_DISPATCHES) == true && status.isFinal
            )
        }
    }

    fun onPhotoCaptured(base64: String?) = _state.update { it.copy(pendingPhoto = base64, error = null) }

    fun onLocationCaptured(lat: Double?, lng: Double?) = _state.update { it.copy(pendingLat = lat, pendingLng = lng) }

    fun startRoute() = changeStatus(DispatchStatus.IN_ROUTE, "Despacho en ruta")

    fun cancel() = changeStatus(DispatchStatus.CANCELLED, "Despacho cancelado; el stock fue devuelto al inventario")

    /** La entrega exige foto de comprobante; la ubicación es opcional (si el usuario negó el permiso). */
    fun confirmDelivery() {
        val s = _state.value
        if (s.pendingPhoto.isNullOrBlank()) {
            _state.update { it.copy(error = "Toma la foto del comprobante antes de confirmar la entrega") }
            return
        }
        changeStatus(DispatchStatus.DELIVERED, "Entrega confirmada", s.pendingPhoto, s.pendingLat, s.pendingLng)
    }

    private fun changeStatus(
        target: DispatchStatus,
        successMessage: String,
        photo: String? = null,
        lat: Double? = null,
        lng: Double? = null
    ) {
        val current = _state.value.dispatch ?: return
        if (_state.value.working) return
        try {
            current.status.requireMoveTo(target)
        } catch (e: AppException) {
            _state.update { it.copy(error = e.message) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(working = true, error = null, message = null) }
            runCatchingApp { repo.changeStatus(dispatchId, target, photo, lat, lng) }
                .onSuccess { d ->
                    applyDispatch(d)
                    _state.update { it.copy(message = successMessage, pendingPhoto = null, pendingLat = null, pendingLng = null) }
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(working = false) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            runCatchingApp { repo.delete(dispatchId) }
                .onSuccess { _state.update { it.copy(deleted = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
