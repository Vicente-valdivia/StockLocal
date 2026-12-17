package cl.stocklocal.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.stocklocal.app.StockLocalApp
import cl.stocklocal.app.di.AppContainer
import cl.stocklocal.app.viewmodel.AppViewModelFactory

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer no provisto") }

/** Los Scaffold internos no agregan insets: ya los resuelve el Scaffold raíz (modo edge-to-edge). */
val NoInsets = WindowInsets(0, 0, 0, 0)

/** Obtiene un ViewModel usando la fábrica de la app. `key` distingue instancias con distinto id. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    productId: Long? = null,
    dispatchId: Long? = null
): VM {
    val container = LocalContainer.current
    return viewModel<VM>(key = key, factory = AppViewModelFactory(container, productId, dispatchId))
}

@Composable
fun rememberContainer(): AppContainer =
    (LocalContext.current.applicationContext as StockLocalApp).container
