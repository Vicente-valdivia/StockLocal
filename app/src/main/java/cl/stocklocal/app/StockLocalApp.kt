package cl.stocklocal.app

import android.app.Application
import cl.stocklocal.app.di.AppContainer

class StockLocalApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
