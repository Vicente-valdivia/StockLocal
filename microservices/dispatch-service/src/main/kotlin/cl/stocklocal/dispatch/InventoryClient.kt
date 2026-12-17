package cl.stocklocal.dispatch

import cl.stocklocal.common.ApiException
import cl.stocklocal.common.ErrorBody
import cl.stocklocal.common.StockItemResult
import cl.stocklocal.common.StockOpRequest
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

/** Cliente HTTP hacia inventory-service. Reenvía el token del usuario que originó la operación. */
@Component
class InventoryClient(
    @Value("\${stocklocal.inventory-url}") baseUrl: String,
    private val mapper: ObjectMapper
) {
    private val client: RestClient = RestClient.builder().baseUrl(baseUrl).build()
    private val listType = object : ParameterizedTypeReference<List<StockItemResult>>() {}

    fun discount(authHeader: String, request: StockOpRequest): List<StockItemResult> =
        post("/stock/discount", authHeader, request)

    fun restore(authHeader: String, request: StockOpRequest): List<StockItemResult> =
        post("/stock/restore", authHeader, request)

    private fun post(path: String, authHeader: String, body: StockOpRequest): List<StockItemResult> {
        try {
            return client.post()
                .uri(path)
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(listType) ?: emptyList()
        } catch (e: RestClientResponseException) {
            val message = try {
                mapper.readValue<ErrorBody>(e.responseBodyAsString).message
            } catch (ex: Exception) {
                "Error en el servicio de inventario"
            }
            throw ApiException(HttpStatus.valueOf(e.statusCode.value()), message)
        } catch (e: ResourceAccessException) {
            throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de inventario no está disponible")
        }
    }
}
