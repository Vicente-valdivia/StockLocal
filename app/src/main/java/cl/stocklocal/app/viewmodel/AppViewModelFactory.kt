package cl.stocklocal.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cl.stocklocal.app.di.AppContainer

/**
 * Fábrica única de ViewModels. Los que necesitan un id (producto / despacho) lo reciben
 * como parámetro de [ScopedFactory].
 */
@Suppress("UNCHECKED_CAST")
class AppViewModelFactory(
    private val container: AppContainer,
    private val productId: Long? = null,
    private val dispatchId: Long? = null
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val auth = container.authRepository
        val products = container.productRepository
        val dispatches = container.dispatchRepository
        return when (modelClass) {
            SessionViewModel::class.java -> SessionViewModel(auth)
            LoginViewModel::class.java -> LoginViewModel(auth)
            RegisterViewModel::class.java -> RegisterViewModel(auth)
            RecoverViewModel::class.java -> RecoverViewModel(auth)
            ProfileViewModel::class.java -> ProfileViewModel(auth)
            UsersViewModel::class.java -> UsersViewModel(auth)
            DashboardViewModel::class.java -> DashboardViewModel(auth, products, dispatches, container.indicatorsRepository)
            ProductsViewModel::class.java -> ProductsViewModel(products, auth)
            ProductFormViewModel::class.java -> ProductFormViewModel(products, productId)
            ProductDetailViewModel::class.java -> ProductDetailViewModel(products, auth, requireNotNull(productId))
            DispatchListViewModel::class.java -> DispatchListViewModel(dispatches, auth)
            DispatchFormViewModel::class.java -> DispatchFormViewModel(dispatches, products, auth, dispatchId)
            DispatchDetailViewModel::class.java -> DispatchDetailViewModel(dispatches, auth, requireNotNull(dispatchId))
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        } as T
    }
}
