package cl.stocklocal.app.di

import android.content.Context
import androidx.room.Room
import cl.stocklocal.app.data.local.AppDatabase
import cl.stocklocal.app.data.local.SessionStore
import cl.stocklocal.app.data.remote.ApiFactory
import cl.stocklocal.app.data.repository.AuthRepositoryImpl
import cl.stocklocal.app.data.repository.DispatchRepositoryImpl
import cl.stocklocal.app.data.repository.IndicatorsRepositoryImpl
import cl.stocklocal.app.data.repository.ProductRepositoryImpl
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.repository.DispatchRepository
import cl.stocklocal.app.domain.repository.IndicatorsRepository
import cl.stocklocal.app.domain.repository.ProductRepository

/** Inyección de dependencias manual: un único lugar donde se construyen y conectan las capas. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase = Room.databaseBuilder(appContext, AppDatabase::class.java, "stocklocal.db")
        .fallbackToDestructiveMigration()
        .build()

    private val sessionStore = SessionStore(appContext)
    private val apis = ApiFactory(sessionStore)

    val authRepository: AuthRepository = AuthRepositoryImpl(apis.authApi, sessionStore, database)
    val productRepository: ProductRepository = ProductRepositoryImpl(apis.inventoryApi, database.productDao())
    val dispatchRepository: DispatchRepository = DispatchRepositoryImpl(apis.dispatchApi, database.dispatchDao())
    val indicatorsRepository: IndicatorsRepository = IndicatorsRepositoryImpl(apis.indicatorsApi)
}
