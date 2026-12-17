package cl.stocklocal.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import cl.stocklocal.app.R
import cl.stocklocal.app.ui.navigation.AuthNavGraph
import cl.stocklocal.app.ui.navigation.MainNavGraph
import cl.stocklocal.app.viewmodel.SessionState
import cl.stocklocal.app.viewmodel.SessionViewModel

/** Raíz de la app: decide entre Splash, flujo de autenticación o app principal según la sesión. */
@Composable
fun AppRoot() {
    val sessionVm: SessionViewModel = appViewModel()
    val state by sessionVm.state.collectAsState()

    AnimatedContent(
        targetState = when (val s = state) {
            SessionState.Loading -> "loading"
            is SessionState.Ready -> if (s.session == null) "auth" else "main"
        },
        transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
        label = "root"
    ) { target ->
        when (target) {
            "loading" -> SplashScreen()
            "auth" -> AuthNavGraph()
            else -> {
                val session = (state as? SessionState.Ready)?.session
                if (session != null) MainNavGraph(session = session, onLogout = sessionVm::logout)
                else SplashScreen()
            }
        }
    }
}

@Composable
fun SplashScreen() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(700)) }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "Logo StockLocal",
                modifier = Modifier
                    .size(140.dp)
                    .scale(0.6f + 0.4f * progress.value)
                    .alpha(progress.value)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "StockLocal",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(progress.value)
            )
            Text(
                "Inventario y despachos",
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                modifier = Modifier.alpha(progress.value)
            )
        }
    }
}
