package cl.stocklocal.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.stocklocal.app.R
import cl.stocklocal.app.ui.appViewModel
import cl.stocklocal.app.ui.components.AppTextField
import cl.stocklocal.app.ui.components.LoadingButton
import cl.stocklocal.app.ui.components.MessageBanner
import cl.stocklocal.app.viewmodel.LoginViewModel
import cl.stocklocal.app.viewmodel.RecoverStep
import cl.stocklocal.app.viewmodel.RecoverViewModel
import cl.stocklocal.app.viewmodel.RegisterViewModel

/** Estructura común de las pantallas de acceso: cabecera de marca + tarjeta con el formulario. */
@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            } else {
                Spacer(Modifier.height(24.dp))
            }
            Box(
                modifier = Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.ic_logo), contentDescription = "Logo", modifier = Modifier.size(72.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) { content() }
            }
        }
    }
}

@Composable
fun LoginScreen(onRegister: () -> Unit, onRecover: () -> Unit) {
    val vm: LoginViewModel = appViewModel()
    val s by vm.state.collectAsState()

    AuthScaffold(title = "Bienvenido a StockLocal", subtitle = "Ingresa para gestionar tu inventario y despachos") {
        MessageBanner(message = s.error, isError = true)
        AppTextField(
            value = s.email, onValueChange = vm::onEmailChange, label = "Correo electrónico",
            leadingIcon = Icons.Filled.Email, error = s.emailError, keyboardType = KeyboardType.Email
        )
        AppTextField(
            value = s.password, onValueChange = vm::onPasswordChange, label = "Contraseña",
            leadingIcon = Icons.Filled.Lock, error = s.passwordError, isPassword = true
        )
        TextButton(onClick = onRecover, modifier = Modifier.align(Alignment.End)) {
            Text("¿Olvidaste tu contraseña?")
        }
        LoadingButton(text = "Iniciar sesión", onClick = vm::submit, loading = s.loading)
        TextButton(onClick = onRegister, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("¿No tienes cuenta? Regístrate")
        }
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit) {
    val vm: RegisterViewModel = appViewModel()
    val s by vm.state.collectAsState()

    AuthScaffold(title = "Crear cuenta", subtitle = "Regístrate para empezar. Un administrador podrá ajustar tu rol.", onBack = onBack) {
        MessageBanner(message = s.error, isError = true)
        AppTextField(
            value = s.name, onValueChange = vm::onNameChange, label = "Nombre completo",
            leadingIcon = Icons.Filled.Person, error = s.nameError
        )
        AppTextField(
            value = s.email, onValueChange = vm::onEmailChange, label = "Correo electrónico",
            leadingIcon = Icons.Filled.Email, error = s.emailError, keyboardType = KeyboardType.Email
        )
        AppTextField(
            value = s.password, onValueChange = vm::onPasswordChange, label = "Contraseña (mín. 8, letras y números)",
            leadingIcon = Icons.Filled.Lock, error = s.passwordError, isPassword = true
        )
        AppTextField(
            value = s.confirm, onValueChange = vm::onConfirmChange, label = "Confirmar contraseña",
            leadingIcon = Icons.Filled.Lock, error = s.confirmError, isPassword = true
        )
        LoadingButton(text = "Crear cuenta", onClick = vm::submit, loading = s.loading)
    }
}

@Composable
fun RecoverScreen(onBack: () -> Unit) {
    val vm: RecoverViewModel = appViewModel()
    val s by vm.state.collectAsState()

    AuthScaffold(
        title = "Recuperar contraseña",
        subtitle = "Te enviaremos un código de 6 dígitos para crear una nueva contraseña",
        onBack = onBack
    ) {
        AnimatedContent(
            targetState = s.step,
            transitionSpec = {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
            },
            label = "recoverStep"
        ) { step ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    RecoverStep.EMAIL -> {
                        MessageBanner(message = s.error, isError = true)
                        AppTextField(
                            value = s.email, onValueChange = vm::onEmailChange, label = "Correo electrónico",
                            leadingIcon = Icons.Filled.Email, error = s.emailError, keyboardType = KeyboardType.Email
                        )
                        LoadingButton(text = "Enviar código", onClick = vm::requestCode, loading = s.loading)
                    }
                    RecoverStep.CODE -> {
                        MessageBanner(message = s.info, isError = false)
                        if (s.demoCode != null) {
                            // Modo demostración: no hay servidor de correo, el código se muestra aquí.
                            MessageBanner(message = "Modo demo — tu código es ${s.demoCode}", isError = false)
                        }
                        MessageBanner(message = s.error, isError = true)
                        AppTextField(
                            value = s.code, onValueChange = vm::onCodeChange, label = "Código de 6 dígitos",
                            leadingIcon = Icons.Filled.Pin, error = s.codeError, keyboardType = KeyboardType.NumberPassword
                        )
                        AppTextField(
                            value = s.newPassword, onValueChange = vm::onPasswordChange, label = "Nueva contraseña",
                            leadingIcon = Icons.Filled.Lock, error = s.passwordError, isPassword = true
                        )
                        AppTextField(
                            value = s.confirm, onValueChange = vm::onConfirmChange, label = "Confirmar contraseña",
                            leadingIcon = Icons.Filled.Lock, error = s.confirmError, isPassword = true
                        )
                        LoadingButton(text = "Cambiar contraseña", onClick = vm::resetPassword, loading = s.loading)
                    }
                    RecoverStep.DONE -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                Icons.Filled.CheckCircle, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("¡Contraseña actualizada!", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(12.dp))
                            LoadingButton(text = "Ir a iniciar sesión", onClick = onBack, loading = false)
                        }
                    }
                }
            }
        }
    }
}
