package cl.stocklocal.app.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.stocklocal.app.domain.model.Indicator
import cl.stocklocal.app.domain.model.Permission
import cl.stocklocal.app.ui.NoInsets
import cl.stocklocal.app.ui.appViewModel
import cl.stocklocal.app.ui.components.MessageBanner
import cl.stocklocal.app.ui.components.formatClp
import cl.stocklocal.app.ui.theme.Amber
import cl.stocklocal.app.ui.theme.Danger
import cl.stocklocal.app.ui.theme.Info
import cl.stocklocal.app.ui.theme.Success
import cl.stocklocal.app.viewmodel.DashboardViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    onOpenProducts: () -> Unit,
    onOpenDispatches: () -> Unit,
    onNewDispatch: () -> Unit,
    onNewProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit
) {
    val vm: DashboardViewModel = appViewModel()
    val s by vm.state.collectAsState()
    val role = s.user?.role

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = "Inicio", actions = {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (s.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            MessageBanner(message = s.error, isError = true)

            // Saludo + rol
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Hola, ${s.user?.name?.substringBefore(' ').orEmpty()}",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
                    )
                    Text(role?.description().orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Resumen de despachos con contadores animados
            Text("Despachos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CounterCard("Pendientes", s.summary?.pending, Amber, Modifier.weight(1f))
                CounterCard("En ruta", s.summary?.inRoute, Info, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CounterCard("Entregados", s.summary?.delivered, Success, Modifier.weight(1f))
                CounterCard("Cancelados", s.summary?.cancelled, Danger, Modifier.weight(1f))
            }
            s.summary?.let {
                Text(
                    "Monto entregado: ${formatClp(it.deliveredAmount)}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Acciones rápidas según permisos
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (role?.can(Permission.CREATE_DISPATCHES) == true) {
                    OutlinedButton(onClick = onNewDispatch, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LocalShipping, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Nuevo despacho")
                    }
                }
                if (role?.can(Permission.MANAGE_PRODUCTS) == true) {
                    OutlinedButton(onClick = onNewProduct, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.AddBox, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Nuevo producto")
                    }
                }
                if (role?.can(Permission.CREATE_DISPATCHES) != true && role?.can(Permission.MANAGE_PRODUCTS) != true) {
                    OutlinedButton(onClick = onOpenDispatches, modifier = Modifier.weight(1f)) { Text("Ver mis despachos") }
                }
            }

            // Alerta de stock bajo
            if (s.canViewProducts) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, null, tint = Amber)
                            Spacer(Modifier.width(8.dp))
                            Text("Stock bajo (${s.lowStock.size})", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (s.lowStock.isEmpty()) {
                            Text("Todo el inventario está sobre el mínimo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            s.lowStock.take(4).forEach { p ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { onOpenProduct(p.id) }.padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(p.name, modifier = Modifier.weight(1f))
                                    Text("${p.stock} / mín. ${p.minStock}", color = Danger, fontWeight = FontWeight.Medium)
                                }
                            }
                            if (s.lowStock.size > 4) {
                                Text(
                                    "Ver todos", color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(onClick = onOpenProducts).padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // API externa: indicadores económicos
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Indicadores económicos", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (s.loadingIndicators) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else IconButton(onClick = vm::loadIndicators) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar indicadores") }
                    }
                    Text("Fuente: mindicador.cl", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    val ind = s.indicators
                    when {
                        ind != null -> {
                            IndicatorRow("Dólar", ind.dollar)
                            IndicatorRow("Euro", ind.euro)
                            IndicatorRow("UF", ind.uf)
                        }
                        s.indicatorsError != null -> Text(s.indicatorsError.orEmpty(), color = MaterialTheme.colorScheme.error)
                        else -> Text("Cargando…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterCard(label: String, value: Int?, color: Color, modifier: Modifier = Modifier) {
    val animated by animateIntAsState(targetValue = value ?: 0, animationSpec = tween(700), label = "counter")
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp)) {
            Text(if (value == null) "–" else animated.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun IndicatorRow(label: String, indicator: Indicator?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(
            indicator?.let { "$" + NumberFormat.getNumberInstance(Locale("es", "CL")).apply { maximumFractionDigits = 2 }.format(it.value) } ?: "—",
            fontWeight = FontWeight.Medium
        )
    }
}
