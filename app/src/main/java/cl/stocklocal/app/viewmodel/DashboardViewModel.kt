package cl.stocklocal.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.stocklocal.app.domain.model.DispatchSummary
import cl.stocklocal.app.domain.model.Indicators
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.repository.DispatchRepository
import cl.stocklocal.app.domain.repository.IndicatorsRepository
import cl.stocklocal.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val user: User? = null,
    val summary: DispatchSummary? = null,
    val lowStock: List<Product> = emptyList(),
    val canViewProducts: Boolean = false,
    val indicators: Indicators? = null,
    val loadingIndicators: Boolean = false,
    val indicatorsError: String? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class DashboardViewModel(
    private val auth: AuthRepository,
    private val products: ProductRepository,
    private val dispatches: DispatchRepository,
    private val indicators: IndicatorsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.session.collect { s ->
                val canView = s?.user?.role?.can(Permission.VIEW_PRODUCTS) == true
                _state.update { it.copy(user = s?.user, canViewProducts = canView) }
            }
        }
        viewModelScope.launch {
            products.products.collect { list -> _state.update { it.copy(lowStock = list.filter { p -> p.isLowStock }) } }
        }
        refresh()
    }

    fun refresh() {
        loadInternal()
        loadIndicators()
    }

    private fun loadInternal() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { dispatches.summary() }
                .onSuccess { s -> _state.update { it.copy(summary = s) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            if (_state.value.canViewProducts) runCatchingApp { products.refresh() }
            _state.update { it.copy(loading = false) }
        }
    }

    /** La API externa se consulta aparte: si falla, el resto del tablero sigue funcionando. */
    fun loadIndicators() {
        viewModelScope.launch {
            _state.update { it.copy(loadingIndicators = true, indicatorsError = null) }
            runCatchingApp { indicators.fetch() }
                .onSuccess { i -> _state.update { it.copy(indicators = i) } }
                .onFailure { e -> _state.update { it.copy(indicatorsError = e.userMessage()) } }
            _state.update { it.copy(loadingIndicators = false) }
        }
    }
}
