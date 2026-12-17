package cl.stocklocal.app.data.repository

import cl.stocklocal.app.data.local.ProductDao
import cl.stocklocal.app.data.mapper.toDomain
import cl.stocklocal.app.data.mapper.toEntity
import cl.stocklocal.app.data.remote.InventoryApi
import cl.stocklocal.app.data.remote.MovementRequest
import cl.stocklocal.app.data.remote.ProductRequest
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.AppException
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.domain.model.ProductDraft
import cl.stocklocal.app.domain.model.StockMovement
import cl.stocklocal.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProductRepositoryImpl(
    private val inventoryApi: InventoryApi,
    private val productDao: ProductDao
) : ProductRepository {

    override val products: Flow<List<Product>> = productDao.observeProducts().map { list ->
        list.map { it.toDomain() }
    }

    override fun observe(id: Long): Flow<Product?> = productDao.observeProduct(id).map {
        it?.toDomain()
    }

    private suspend fun <T> safe(call: suspend () -> T): T {
        return try {
            call()
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            val msg = try {
                val json = com.google.gson.JsonParser.parseString(errorBody).asJsonObject
                json.get("message")?.asString ?: "Error del servidor (${e.code()})"
            } catch (_: Exception) {
                "Error del servidor (${e.code()})"
            }
            throw ApiError(e.code(), msg)
        } catch (e: java.io.IOException) {
            throw NetworkException("Sin conexión o servidor no disponible", e)
        } catch (e: AppException) {
            throw e
        } catch (e: Exception) {
            throw NetworkException(e.localizedMessage ?: "Error de red", e)
        }
    }

    override suspend fun refresh() {
        try {
            val dtos = safe { inventoryApi.getProducts() }
            val entities = dtos.map { it.toDomain().toEntity() }
            productDao.insertAll(entities)
        } catch (e: Exception) {
            if (productDao.getProducts().isEmpty()) {
                throw e
            }
        }
    }

    override suspend fun create(draft: ProductDraft): Product = safe {
        val req = ProductRequest(
            sku = draft.sku,
            name = draft.name,
            description = draft.description,
            category = draft.category,
            price = draft.price,
            stock = draft.stock,
            minStock = draft.minStock,
            photoBase64 = draft.photoBase64
        )
        val dto = inventoryApi.createProduct(req)
        val product = dto.toDomain()
        productDao.insert(product.toEntity())
        product
    }

    override suspend fun update(id: Long, draft: ProductDraft): Product = safe {
        val req = ProductRequest(
            sku = draft.sku,
            name = draft.name,
            description = draft.description,
            category = draft.category,
            price = draft.price,
            stock = draft.stock,
            minStock = draft.minStock,
            photoBase64 = draft.photoBase64
        )
        val dto = inventoryApi.updateProduct(id, req)
        val product = dto.toDomain()
        productDao.insert(product.toEntity())
        product
    }

    override suspend fun delete(id: Long): Unit = safe {
        inventoryApi.deleteProduct(id)
        refresh()
    }

    override suspend fun registerMovement(
        productId: Long,
        type: MovementType,
        quantity: Int,
        note: String
    ): Product = safe {
        val req = MovementRequest(type = type.code, quantity = quantity, note = note)
        val dto = inventoryApi.registerMovement(productId, req)
        val product = dto.toDomain()
        productDao.insert(product.toEntity())
        product
    }

    override suspend fun movements(productId: Long): List<StockMovement> = safe {
        inventoryApi.getMovements(productId).map { it.toDomain() }
    }
}
