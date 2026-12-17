package cl.stocklocal.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import cl.stocklocal.app.domain.model.MovementType
import cl.stocklocal.app.domain.model.Product
import cl.stocklocal.app.ui.NoInsets
import cl.stocklocal.app.ui.appViewModel
import cl.stocklocal.app.ui.components.AppTextField
import cl.stocklocal.app.ui.components.Base64Thumbnail
import cl.stocklocal.app.ui.components.EmptyState
import cl.stocklocal.app.ui.components.LabeledValue
import cl.stocklocal.app.ui.components.LoadingButton
import cl.stocklocal.app.ui.components.MessageBanner
import cl.stocklocal.app.ui.components.StockBadge
import cl.stocklocal.app.ui.components.formatClp
import cl.stocklocal.app.ui.device.rememberBase64Image
import cl.stocklocal.app.ui.device.rememberCameraCapture
import cl.stocklocal.app.viewmodel.ProductDetailViewModel
import cl.stocklocal.app.viewmodel.ProductFormViewModel
import cl.stocklocal.app.viewmodel.ProductsViewModel

// ------------------------------------------------------------------ Listado
@Composable
fun ProductListScreen(onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val vm: ProductsViewModel = appViewModel()
    val s by vm.state.collectAsState()

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = "Productos", actions = {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
            })
        },
        floatingActionButton = {
            if (s.canManage) {
                FloatingActionButton(onClick = onNew) { Icon(Icons.Filled.Add, contentDescription = "Nuevo producto") }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedTextField(
                value = s.query,
                onValueChange = vm::onQueryChange,
                placeholder = { Text("Buscar por nombre, SKU o categoría") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !s.onlyLowStock, onClick = { vm.onLowStockToggle(false) }, label = { Text("Todos") })
                FilterChip(
                    selected = s.onlyLowStock, onClick = { vm.onLowStockToggle(true) }, label = { Text("Stock bajo") },
                    leadingIcon = { Icon(Icons.Filled.Warning, null, Modifier.size(16.dp)) }
                )
            }
            if (s.error != null) {
                MessageBanner(
                    message = if (s.all.isNotEmpty()) "${s.error} Mostrando datos guardados en el dispositivo." else s.error,
                    isError = true, modifier = Modifier.padding(16.dp)
                )
            }
            if (s.visible.isEmpty() && !s.loading) {
                EmptyState(
                    title = if (s.all.isEmpty()) "Aún no hay productos" else "Sin resultados",
                    subtitle = if (s.all.isEmpty()) "Cuando se registren productos aparecerán aquí." else "Prueba con otra búsqueda o filtro.",
                    icon = Icons.Filled.Inventory2
                )
            }
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(s.visible, key = { it.id }) { product ->
                    ProductCard(product, onClick = { onOpen(product.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ProductCard(product: Product, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Base64Thumbnail(product.photoBase64)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(product.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${product.sku} · ${product.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(formatClp(product.price), fontWeight = FontWeight.Medium)
            }
            // AnimatedContent: el badge hace una transición cuando cambia el stock.
            AnimatedContent(
                targetState = product.stock to product.isLowStock,
                transitionSpec = { (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut()) },
                label = "stockBadge"
            ) { (stock, low) -> StockBadge(stock, low) }
        }
    }
}

// ------------------------------------------------------------------ Detalle y movimientos
@Composable
fun ProductDetailScreen(productId: Long, onBack: () -> Unit, onEdit: () -> Unit) {
    val vm: ProductDetailViewModel = appViewModel(key = "product_$productId", productId = productId)
    val s by vm.state.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = s.product?.name ?: "Producto", onBack = onBack, actions = {
                if (s.canManage) IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                if (s.canDelete) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Eliminar") }
            })
        }
    ) { padding ->
        val product = s.product
        if (product == null) {
            EmptyState("Producto no disponible", "Puede haber sido eliminado.", Icons.Filled.Inventory2, Modifier.padding(padding))
        } else {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val photo = rememberBase64Image(product.photoBase64)
                if (photo != null) {
                    Image(
                        bitmap = photo, contentDescription = "Foto del producto", contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))
                    )
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Ficha", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StockBadge(product.stock, product.isLowStock)
                        }
                        LabeledValue("SKU", product.sku)
                        LabeledValue("Categoría", product.category)
                        LabeledValue("Precio", formatClp(product.price))
                        LabeledValue("Stock mínimo", product.minStock.toString())
                        if (product.description.isNotBlank()) {
                            Text(product.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                MessageBanner(message = s.message, isError = false)
                MessageBanner(message = s.error, isError = true)

                if (s.canMove) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Registrar movimiento", fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MovementType.all.forEach { type ->
                                    FilterChip(selected = s.movementType == type, onClick = { vm.onTypeChange(type) }, label = { Text(type.label) })
                                }
                            }
                            Text(
                                when (s.movementType) {
                                    cl.stocklocal.app.domain.model.Entry -> "Suma unidades al stock (compra o devolución)."
                                    cl.stocklocal.app.domain.model.Exit -> "Resta unidades (merma o uso interno)."
                                    else -> "La cantidad indicada pasa a ser el stock real (conteo físico)."
                                },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AppTextField(
                                value = s.quantity, onValueChange = vm::onQuantityChange, label = "Cantidad",
                                leadingIcon = Icons.Filled.Numbers, error = s.quantityError, keyboardType = KeyboardType.Number
                            )
                            AppTextField(
                                value = s.note, onValueChange = vm::onNoteChange, label = "Nota (opcional)",
                                leadingIcon = Icons.Filled.Notes, error = s.noteError
                            )
                            LoadingButton(text = "Registrar", onClick = vm::registerMovement, loading = s.saving)
                        }
                    }

                    Text("Historial de movimientos", fontWeight = FontWeight.SemiBold)
                    if (s.loadingMovements) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (s.movements.isEmpty() && !s.loadingMovements) {
                        Text("Sin movimientos registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    s.movements.take(30).forEach { m ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().animateContentSize()) {
                            Column(Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${m.type.label} · ${m.quantity} u.", fontWeight = FontWeight.Medium)
                                    Text("${m.previousStock} → ${m.newStock}")
                                }
                                Text(
                                    "${m.userName} · ${m.createdAt.take(16).replace('T', ' ')}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar producto", text = "Esta acción no se puede deshacer.", confirmLabel = "Eliminar",
            onConfirm = { confirmDelete = false; vm.delete() }, onDismiss = { confirmDelete = false }
        )
    }
}

// ------------------------------------------------------------------ Formulario
@Composable
fun ProductFormScreen(productId: Long?, onBack: () -> Unit) {
    val vm: ProductFormViewModel = appViewModel(key = "product_form_${productId ?: "new"}", productId = productId)
    val s by vm.state.collectAsState()

    LaunchedEffect(s.saved) { if (s.saved) onBack() }

    // RECURSO NATIVO: cámara para la foto del producto
    val takePhoto = rememberCameraCapture { base64 -> if (base64 != null) vm.onPhotoChange(base64) }

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = { AppTopBar(title = if (s.isEditing) "Editar producto" else "Nuevo producto", onBack = onBack) }
    ) { padding ->
        if (s.loadingInitial) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { LinearProgressIndicator(Modifier.width(120.dp)) }
        } else {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MessageBanner(message = s.error, isError = true)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Base64Thumbnail(s.photoBase64, size = 96)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = takePhoto) {
                            Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(if (s.photoBase64 == null) "Tomar foto" else "Cambiar foto")
                        }
                        if (s.photoBase64 != null) {
                            OutlinedButton(onClick = { vm.onPhotoChange(null) }) { Text("Quitar foto") }
                        }
                    }
                }

                AppTextField(s.sku, vm::onSkuChange, "SKU (código)", Icons.Filled.QrCode, error = s.skuError)
                AppTextField(s.name, vm::onNameChange, "Nombre del producto", Icons.Filled.Inventory2, error = s.nameError)
                AppTextField(s.category, vm::onCategoryChange, "Categoría", Icons.Filled.Category, error = s.categoryError)
                AppTextField(
                    s.description, vm::onDescriptionChange, "Descripción (opcional)", Icons.Filled.Description,
                    error = s.descriptionError, singleLine = false, minLines = 2
                )
                AppTextField(s.price, vm::onPriceChange, "Precio (CLP)", Icons.Filled.Payments, error = s.priceError, keyboardType = KeyboardType.Number)
                if (!s.isEditing) {
                    AppTextField(s.stock, vm::onStockChange, "Stock inicial", Icons.Filled.Numbers, error = s.stockError, keyboardType = KeyboardType.Number)
                } else {
                    Text(
                        "El stock actual (${s.stock}) se modifica registrando movimientos en la ficha del producto.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AppTextField(s.minStock, vm::onMinStockChange, "Stock mínimo (alerta)", Icons.Filled.Warning, error = s.minStockError, keyboardType = KeyboardType.Number)

                LoadingButton(text = if (s.isEditing) "Guardar cambios" else "Crear producto", onClick = vm::save, loading = s.saving)
            }
        }
    }
}
