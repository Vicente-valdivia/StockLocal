package cl.stocklocal.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.stocklocal.app.domain.model.Dispatch
import cl.stocklocal.app.domain.model.DispatchStatus
import cl.stocklocal.app.ui.NoInsets
import cl.stocklocal.app.ui.appViewModel
import cl.stocklocal.app.ui.components.AppTextField
import cl.stocklocal.app.ui.components.Base64Thumbnail
import cl.stocklocal.app.ui.components.EmptyState
import cl.stocklocal.app.ui.components.LabeledValue
import cl.stocklocal.app.ui.components.LoadingButton
import cl.stocklocal.app.ui.components.MessageBanner
import cl.stocklocal.app.ui.components.StatusChip
import cl.stocklocal.app.ui.components.formatClp
import cl.stocklocal.app.ui.device.rememberBase64Image
import cl.stocklocal.app.ui.device.rememberCameraCapture
import cl.stocklocal.app.ui.device.rememberLocationCapture
import cl.stocklocal.app.viewmodel.DispatchDetailViewModel
import cl.stocklocal.app.viewmodel.DispatchFormViewModel
import cl.stocklocal.app.viewmodel.DispatchListViewModel

// ------------------------------------------------------------------ Listado
@Composable
fun DispatchListScreen(onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val vm: DispatchListViewModel = appViewModel()
    val s by vm.state.collectAsState()

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = "Despachos", actions = {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
            })
        },
        floatingActionButton = {
            if (s.canCreate) FloatingActionButton(onClick = onNew) { Icon(Icons.Filled.Add, contentDescription = "Nuevo despacho") }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = s.filter == null, onClick = { vm.onFilterChange(null) }, label = { Text("Todos") })
                DispatchStatus.entries.forEach { st ->
                    FilterChip(selected = s.filter == st, onClick = { vm.onFilterChange(st) }, label = { Text(st.label) })
                }
            }
            if (s.error != null) {
                MessageBanner(
                    message = if (s.all.isNotEmpty()) "${s.error} Mostrando datos guardados en el dispositivo." else s.error,
                    isError = true, modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (s.visible.isEmpty() && !s.loading) {
                EmptyState(
                    title = "Sin despachos",
                    subtitle = if (s.canCreate) "Crea el primero con el botón +." else "Aquí verás los despachos asignados.",
                    icon = Icons.Filled.LocalShipping
                )
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(s.visible, key = { it.id }) { d -> DispatchCard(d, { onOpen(d.id) }, Modifier.animateItem()) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DispatchCard(d: Dispatch, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.code, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusChip(d.status)
            }
            Text(d.customerName, fontWeight = FontWeight.Medium)
            Text(d.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${d.itemCount} u. · ${d.courierName ?: "Sin repartidor"}", style = MaterialTheme.typography.bodySmall)
                Text(formatClp(d.total), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ------------------------------------------------------------------ Detalle / entrega
@Composable
fun DispatchDetailScreen(dispatchId: Long, onBack: () -> Unit, onEdit: () -> Unit) {
    val vm: DispatchDetailViewModel = appViewModel(key = "dispatch_$dispatchId", dispatchId = dispatchId)
    val s by vm.state.collectAsState()
    var confirmCancel by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }

    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    // RECURSOS NATIVOS: cámara (comprobante) y GPS (punto de entrega)
    val takePhoto = rememberCameraCapture { vm.onPhotoCaptured(it) }
    val getLocation = rememberLocationCapture { point ->
        locationDenied = point == null
        vm.onLocationCaptured(point?.latitude, point?.longitude)
    }

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = s.dispatch?.code ?: "Despacho", onBack = onBack, actions = {
                if (s.canEdit) IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                if (s.canDelete) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Eliminar") }
            })
        }
    ) { padding ->
        val d = s.dispatch
        when {
            s.loading && d == null -> LinearProgressIndicator(Modifier.padding(padding).fillMaxWidth())
            d == null -> EmptyState("Despacho no disponible", s.error ?: "No se pudo cargar.", Icons.Filled.LocalShipping, Modifier.padding(padding))
            else -> Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                MessageBanner(message = s.message, isError = false)
                MessageBanner(message = s.error, isError = true)

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Estado", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StatusChip(d.status)
                        }
                        LabeledValue("Cliente", d.customerName)
                        LabeledValue("Teléfono", d.customerPhone)
                        LabeledValue("Dirección", d.address)
                        LabeledValue("Repartidor", d.courierName ?: "Sin asignar")
                        LabeledValue("Creado por", d.createdByName)
                        if (d.notes.isNotBlank()) LabeledValue("Notas", d.notes)
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Productos", fontWeight = FontWeight.SemiBold)
                        d.items.forEach { LabeledValue("${it.quantity} × ${it.productName}", formatClp(it.subtotal)) }
                        Spacer(Modifier.height(4.dp))
                        LabeledValue("Total", formatClp(d.total))
                    }
                }

                // Comprobante ya registrado
                if (d.status == DispatchStatus.DELIVERED) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Comprobante de entrega", fontWeight = FontWeight.SemiBold)
                            val photo = rememberBase64Image(d.deliveryPhotoBase64)
                            if (photo != null) {
                                Image(
                                    bitmap = photo, contentDescription = "Foto del comprobante", contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }
                            if (d.hasLocation) {
                                LabeledValue("Ubicación", "%.5f, %.5f".format(d.deliveryLat, d.deliveryLng))
                            }
                            d.deliveredAt?.let { LabeledValue("Entregado", it.take(16).replace('T', ' ')) }
                        }
                    }
                }

                // Acciones del repartidor
                if (s.canStart) {
                    LoadingButton(text = "Iniciar ruta", onClick = vm::startRoute, loading = s.working)
                }
                if (s.canDeliver) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Confirmar entrega", fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Base64Thumbnail(s.pendingPhoto, size = 80)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = takePhoto) {
                                        Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                        Text(if (s.pendingPhoto == null) "Foto comprobante" else "Repetir foto")
                                    }
                                    OutlinedButton(onClick = getLocation) {
                                        Icon(Icons.Filled.LocationOn, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                        Text(if (s.pendingLat == null) "Obtener ubicación" else "Ubicación lista")
                                    }
                                }
                            }
                            if (s.pendingLat != null) {
                                Text("📍 %.5f, %.5f".format(s.pendingLat, s.pendingLng), style = MaterialTheme.typography.bodySmall)
                            }
                            if (locationDenied) {
                                Text(
                                    "No se pudo obtener la ubicación (permiso denegado o GPS apagado). Puedes confirmar igualmente.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                                )
                            }
                            LoadingButton(text = "Confirmar entrega", onClick = vm::confirmDelivery, loading = s.working)
                        }
                    }
                }
                if (s.canCancel) {
                    OutlinedButton(onClick = { confirmCancel = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Cancel, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Cancelar despacho")
                    }
                }
            }
        }
    }

    if (confirmCancel) {
        ConfirmDialog(
            title = "Cancelar despacho", text = "El stock de los productos volverá al inventario.", confirmLabel = "Cancelar despacho",
            onConfirm = { confirmCancel = false; vm.cancel() }, onDismiss = { confirmCancel = false }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar despacho", text = "Se eliminará el registro definitivamente.", confirmLabel = "Eliminar",
            onConfirm = { confirmDelete = false; vm.delete() }, onDismiss = { confirmDelete = false }
        )
    }
}

// ------------------------------------------------------------------ Formulario
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchFormScreen(dispatchId: Long?, onBack: () -> Unit) {
    val vm: DispatchFormViewModel = appViewModel(key = "dispatch_form_${dispatchId ?: "new"}", dispatchId = dispatchId)
    val s by vm.state.collectAsState()
    var courierMenu by remember { mutableStateOf(false) }

    LaunchedEffect(s.saved) { if (s.saved) onBack() }

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = { AppTopBar(title = if (s.isEditing) "Editar despacho" else "Nuevo despacho", onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            MessageBanner(message = s.error, isError = true)

            Text("Datos del cliente", fontWeight = FontWeight.SemiBold)
            AppTextField(s.customerName, vm::onCustomerNameChange, "Nombre del cliente", Icons.Filled.Person, error = s.customerNameError)
            AppTextField(s.customerPhone, vm::onCustomerPhoneChange, "Teléfono", Icons.Filled.Phone, error = s.customerPhoneError, keyboardType = KeyboardType.Phone)
            AppTextField(s.address, vm::onAddressChange, "Dirección de entrega", Icons.Filled.Home, error = s.addressError)
            AppTextField(s.notes, vm::onNotesChange, "Notas (opcional)", Icons.Filled.Notes, error = s.notesError, singleLine = false, minLines = 2)

            ExposedDropdownMenuBox(expanded = courierMenu, onExpandedChange = { courierMenu = it }) {
                OutlinedTextField(
                    value = s.courier?.name ?: "Sin asignar",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Repartidor") },
                    leadingIcon = { Icon(Icons.Filled.Route, null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courierMenu) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = courierMenu, onDismissRequest = { courierMenu = false }) {
                    DropdownMenuItem(text = { Text("Sin asignar") }, onClick = { vm.onCourierChange(null); courierMenu = false })
                    s.couriers.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { vm.onCourierChange(c); courierMenu = false })
                    }
                }
            }

            if (!s.isEditing) {
                Text("Productos", fontWeight = FontWeight.SemiBold)
                if (s.itemsError != null) {
                    Text(s.itemsError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                val available = s.products.filter { it.stock > 0 || (s.quantities[it.id] ?: 0) > 0 }
                if (available.isEmpty()) {
                    Text("No hay productos con stock disponible.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                available.forEach { p ->
                    val qty = s.quantities[p.id] ?: 0
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Base64Thumbnail(p.photoBase64, size = 48)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text("${formatClp(p.price)} · disp. ${p.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedIconButton(onClick = { vm.setQuantity(p.id, qty - 1) }, enabled = qty > 0, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Remove, contentDescription = "Quitar uno")
                            }
                            Text("$qty", modifier = Modifier.width(32.dp), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            FilledIconButton(onClick = { vm.setQuantity(p.id, qty + 1) }, enabled = qty < p.stock, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = "Agregar uno")
                            }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().animateContentSize()) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.itemCount} unidades", fontWeight = FontWeight.Medium)
                        Text("Total ${formatClp(s.total)}", fontWeight = FontWeight.Bold)
                    }
                }
            }

            LoadingButton(text = if (s.isEditing) "Guardar cambios" else "Crear despacho", onClick = vm::save, loading = s.saving)
        }
    }
}
