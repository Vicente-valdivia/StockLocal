package cl.stocklocal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import cl.stocklocal.app.ui.AppRoot
import cl.stocklocal.app.ui.LocalContainer
import cl.stocklocal.app.ui.theme.StockLocalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as StockLocalApp).container
        setContent {
            StockLocalTheme {
                CompositionLocalProvider(LocalContainer provides container) {
                    AppRoot()
                }
            }
        }
    }
}
