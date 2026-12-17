package cl.stocklocal.app.data.repository

import cl.stocklocal.app.data.remote.IndicatorsApi
import cl.stocklocal.app.domain.model.Indicator
import cl.stocklocal.app.domain.model.Indicators
import cl.stocklocal.app.domain.repository.IndicatorsRepository

class IndicatorsRepositoryImpl(
    private val indicatorsApi: IndicatorsApi
) : IndicatorsRepository {

    override suspend fun fetch(): Indicators {
        return try {
            val dto = indicatorsApi.getIndicators()
            Indicators(
                dollar = dto.dolar?.let { Indicator(it.codigo, it.valor) },
                uf = dto.uf?.let { Indicator(it.codigo, it.valor) },
                euro = dto.euro?.let { Indicator(it.codigo, it.valor) }
            )
        } catch (_: Exception) {
            // Error aislado: si falla mindicador.cl, devolvemos indicadores nulos para que el tablero no falle
            Indicators(null, null, null)
        }
    }
}
