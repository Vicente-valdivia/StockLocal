package cl.stocklocal.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.ui.NoInsets
import cl.stocklocal.app.ui.appViewModel
import cl.stocklocal.app.ui.components.AppTextField
import cl.stocklocal.app.ui.components.EmptyState
import cl.stocklocal.app.ui.components.LoadingButton
import cl.stocklocal.app.ui.components.MessageBanner
import cl.stocklocal.app.viewmodel.ProfileViewModel
import cl.stocklocal.app.viewmodel.UsersViewModel

// ------------------------------------------------------------------ Usuarios (admin)
@Composable
fun UsersScreen() {
    val vm: UsersViewModel = appViewModel()
    val s by vm.state.collectAsState()
    var roleDialogFor by remember { mutableStateOf<User?>(null) }
    var deleteFor by remember { mutableStateOf<User?>(null) }

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            AppTopBar(title = "Usuarios", actions = {
                IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
            })
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                MessageBanner(message = s.message, isError = false)
                MessageBanner(message = s.error, isError = true)
            }
            if (s.users.isEmpty() && !s.loading) {
                EmptyState("Sin usuarios", "No se pudieron cargar los usuarios.", Icons.Filled.Group)
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(s.users, key = { it.id }) { u ->
                    val isMe = u.id == s.currentUserId
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(u.name + if (isMe) " (tú)" else "", fontWeight = FontWeight.SemiBold)
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(u.role.label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                            }
                            if (!isMe) {
                                OutlinedButton(onClick = { roleDialogFor = u }) { Text("Rol") }
                                IconButton(onClick = { deleteFor = u }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    roleDialogFor?.let { user ->
        AlertDialog(
            onDismissRequest = { roleDialogFor = null },
            title = { Text("Rol de ${user.name}") },
            text = {
                Column {
                    Role.all.forEach { role ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = user.role == role, onClick = { vm.changeRole(user, role); roleDialogFor = null })
                            Column {
                                Text(role.label, fontWeight = FontWeight.Medium)
                                Text(role.description(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { roleDialogFor = null }) { Text("Cerrar") } }
        )
    }
    deleteFor?.let { user ->
        ConfirmDialog(
            title = "Eliminar usuario", text = "¿Eliminar la cuenta de ${user.name}?", confirmLabel = "Eliminar",
            onConfirm = { vm.delete(user); deleteFor = null }, onDismiss = { deleteFor = null }
        )
    }
}

// ------------------------------------------------------------------ Perfil
@Composable
fun ProfileScreen(onLogout: () -> Unit) {
    val vm: ProfileViewModel = appViewModel()
    val s by vm.state.collectAsState()

    Scaffold(contentWindowInsets = NoInsets, topBar = { AppTopBar(title = "Mi perfil") }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MessageBanner(message = s.message, isError = false)
            MessageBanner(message = s.error, isError = true)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Badge, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(s.user?.role?.label.orEmpty(), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(s.user?.role?.description().orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            }

            AppTextField(s.name, vm::onNameChange, "Nombre completo", Icons.Filled.Person, error = s.nameError)
            AppTextField(s.user?.email.orEmpty(), {}, "Correo (no editable)", Icons.Filled.Email, enabled = false)
            AppTextField(s.phone, vm::onPhoneChange, "Teléfono (opcional)", Icons.Filled.Phone, error = s.phoneError, keyboardType = KeyboardType.Phone)
            LoadingButton(text = "Guardar cambios", onClick = vm::save, loading = s.saving)

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}
