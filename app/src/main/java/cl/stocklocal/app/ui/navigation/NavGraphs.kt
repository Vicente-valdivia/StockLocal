package cl.stocklocal.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.ui.screens.DashboardScreen
import cl.stocklocal.app.ui.screens.DispatchDetailScreen
import cl.stocklocal.app.ui.screens.DispatchFormScreen
import cl.stocklocal.app.ui.screens.DispatchListScreen
import cl.stocklocal.app.ui.screens.LoginScreen
import cl.stocklocal.app.ui.screens.ProductDetailScreen
import cl.stocklocal.app.ui.screens.ProductFormScreen
import cl.stocklocal.app.ui.screens.ProductListScreen
import cl.stocklocal.app.ui.screens.ProfileScreen
import cl.stocklocal.app.ui.screens.RecoverScreen
import cl.stocklocal.app.ui.screens.RegisterScreen
import cl.stocklocal.app.ui.screens.UsersScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val RECOVER = "recover"

    const val HOME = "home"
    const val PRODUCTS = "products"
    const val DISPATCHES = "dispatches"
    const val USERS = "users"
    const val PROFILE = "profile"

    const val PRODUCT_DETAIL = "product/{id}"
    const val PRODUCT_FORM = "product_form/{id}"
    const val DISPATCH_DETAIL = "dispatch/{id}"
    const val DISPATCH_FORM = "dispatch_form/{id}"

    /** id = -1 significa "nuevo". */
    const val NEW = -1L

    fun productDetail(id: Long) = "product/$id"
    fun productForm(id: Long) = "product_form/$id"
    fun dispatchDetail(id: Long) = "dispatch/$id"
    fun dispatchForm(id: Long) = "dispatch_form/$id"
}

private const val ANIM_MS = 320

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition =
    slideInHorizontally(tween(ANIM_MS)) { it } + fadeIn(tween(ANIM_MS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition =
    slideOutHorizontally(tween(ANIM_MS)) { -it / 4 } + fadeOut(tween(ANIM_MS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition =
    slideInHorizontally(tween(ANIM_MS)) { -it / 4 } + fadeIn(tween(ANIM_MS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    slideOutHorizontally(tween(ANIM_MS)) { it } + fadeOut(tween(ANIM_MS))

// ------------------------------------------------------------------ Flujo de acceso
@Composable
fun AuthNavGraph() {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = Routes.LOGIN,
        enterTransition = { enter() },
        exitTransition = { exit() },
        popEnterTransition = { popEnter() },
        popExitTransition = { popExit() }
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(onRegister = { nav.navigate(Routes.REGISTER) }, onRecover = { nav.navigate(Routes.RECOVER) })
        }
        composable(Routes.REGISTER) { RegisterScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.RECOVER) { RecoverScreen(onBack = { nav.popBackStack() }) }
    }
}

// ------------------------------------------------------------------ App principal
private data class Tab(val route: String, val label: String, val icon: ImageVector)

private fun tabsFor(session: Session): List<Tab> {
    val role = session.user.role
    return buildList {
        add(Tab(Routes.HOME, "Inicio", Icons.Filled.Dashboard))
        if (role.can(Permission.VIEW_PRODUCTS)) add(Tab(Routes.PRODUCTS, "Productos", Icons.Filled.Inventory2))
        if (role.can(Permission.VIEW_DISPATCHES)) add(Tab(Routes.DISPATCHES, "Despachos", Icons.Filled.LocalShipping))
        if (role.can(Permission.MANAGE_USERS)) add(Tab(Routes.USERS, "Usuarios", Icons.Filled.ManageAccounts))
        add(Tab(Routes.PROFILE, "Perfil", Icons.Filled.Person))
    }
}

@Composable
fun MainNavGraph(session: Session, onLogout: () -> Unit) {
    val nav = rememberNavController()
    val tabs = tabsFor(session)
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { inner ->
        Box(
            Modifier
                .padding(inner)
                .then(if (showBar) Modifier else Modifier.navigationBarsPadding())
                .imePadding()
        ) {
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                enterTransition = { enter() },
                exitTransition = { exit() },
                popEnterTransition = { popEnter() },
                popExitTransition = { popExit() }
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        onOpenProducts = { nav.navigate(Routes.PRODUCTS) },
                        onOpenDispatches = { nav.navigate(Routes.DISPATCHES) },
                        onNewDispatch = { nav.navigate(Routes.dispatchForm(Routes.NEW)) },
                        onNewProduct = { nav.navigate(Routes.productForm(Routes.NEW)) },
                        onOpenProduct = { nav.navigate(Routes.productDetail(it)) }
                    )
                }
                composable(Routes.PRODUCTS) {
                    ProductListScreen(
                        onOpen = { nav.navigate(Routes.productDetail(it)) },
                        onNew = { nav.navigate(Routes.productForm(Routes.NEW)) }
                    )
                }
                composable(Routes.DISPATCHES) {
                    DispatchListScreen(
                        onOpen = { nav.navigate(Routes.dispatchDetail(it)) },
                        onNew = { nav.navigate(Routes.dispatchForm(Routes.NEW)) }
                    )
                }
                composable(Routes.USERS) { UsersScreen() }
                composable(Routes.PROFILE) { ProfileScreen(onLogout = onLogout) }

                composable(Routes.PRODUCT_DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    val id = it.arguments!!.getLong("id")
                    ProductDetailScreen(
                        productId = id,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(Routes.productForm(id)) }
                    )
                }
                composable(Routes.PRODUCT_FORM, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    val id = it.arguments!!.getLong("id")
                    ProductFormScreen(productId = id.takeIf { v -> v != Routes.NEW }, onBack = { nav.popBackStack() })
                }
                composable(Routes.DISPATCH_DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    val id = it.arguments!!.getLong("id")
                    DispatchDetailScreen(
                        dispatchId = id,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(Routes.dispatchForm(id)) }
                    )
                }
                composable(Routes.DISPATCH_FORM, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    val id = it.arguments!!.getLong("id")
                    DispatchFormScreen(dispatchId = id.takeIf { v -> v != Routes.NEW }, onBack = { nav.popBackStack() })
                }
            }
        }
    }
}
