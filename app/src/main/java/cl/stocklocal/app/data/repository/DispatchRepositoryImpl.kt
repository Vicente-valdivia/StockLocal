package cl.stocklocal.app.data.repository

import cl.stocklocal.app.data.local.DispatchDao
import cl.stocklocal.app.data.mapper.toDomain
import cl.stocklocal.app.data.mapper.toEntity
import cl.stocklocal.app.data.remote.CreateDispatchRequest
import cl.stocklocal.app.data.remote.DispatchApi
import cl.stocklocal.app.data.remote.ItemRequest
import cl.stocklocal.app.data.remote.StatusRequest
import cl.stocklocal.app.data.remote.UpdateDispatchRequest
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.AppException
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchDraft
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.domain.model.DispatchSummary
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.repository.DispatchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DispatchRepositoryImpl(
    private val dispatchApi: DispatchApi,
    private val dispatchDao: DispatchDao
) : DispatchRepository {

    override val dispatches: Flow<List<Dispatch>> = dispatchDao.observeDispatches().map { list ->
        list.map { it.toDomain() }
    }

    override fun observe(id: Long): Flow<Dispatch?> = dispatchDao.observeDispatch(id).map {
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
            val dtos = safe { dispatchApi.getDispatches() }
            val entities = dtos.map { it.toDomain().toEntity() }
            dispatchDao.insertAll(entities)
        } catch (e: Exception) {
            if (dispatchDao.getDispatches().isEmpty()) {
                throw e
            }
        }
    }

    override suspend fun loadDetail(id: Long): Dispatch = safe {
        val dto = dispatchApi.getDispatch(id)
        val dispatch = dto.toDomain()
        dispatchDao.insert(dispatch.toEntity())
        dispatch
    }

    override suspend fun create(draft: DispatchDraft): Dispatch = safe {
        val req = CreateDispatchRequest(
            customerName = draft.customerName,
            customerPhone = draft.customerPhone,
            address = draft.address,
            notes = draft.notes,
            courierId = draft.courier?.id,
            courierName = draft.courier?.name,
            items = draft.items.map { ItemRequest(it.productId, it.quantity) }
        )
        val dto = dispatchApi.createDispatch(req)
        val dispatch = dto.toDomain()
        dispatchDao.insert(dispatch.toEntity())
        dispatch
    }

    override suspend fun update(id: Long, draft: DispatchDraft): Dispatch = safe {
        val req = UpdateDispatchRequest(
            customerName = draft.customerName,
            customerPhone = draft.customerPhone,
            address = draft.address,
            notes = draft.notes,
            courierId = draft.courier?.id,
            courierName = draft.courier?.name
        )
        val dto = dispatchApi.updateDispatch(id, req)
        val dispatch = dto.toDomain()
        dispatchDao.insert(dispatch.toEntity())
        dispatch
    }

    override suspend fun changeStatus(
        id: Long,
        status: DispatchStatus,
        photoBase64: String?,
        latitude: Double?,
        longitude: Double?
    ): Dispatch = safe {
        val req = StatusRequest(
            status = status.code,
            photoBase64 = photoBase64,
            latitude = latitude,
            longitude = longitude
        )
        val dto = dispatchApi.updateStatus(id, req)
        val dispatch = dto.toDomain()
        dispatchDao.insert(dispatch.toEntity())
        dispatch
    }

    override suspend fun delete(id: Long): Unit = safe {
        dispatchApi.deleteDispatch(id)
        refresh()
    }

    override suspend fun summary(): DispatchSummary = safe {
        val dto = dispatchApi.getSummary()
        DispatchSummary(
            pending = dto.pending,
            inRoute = dto.inRoute,
            delivered = dto.delivered,
            cancelled = dto.cancelled,
            deliveredAmount = dto.deliveredAmount
        )
    }
}
