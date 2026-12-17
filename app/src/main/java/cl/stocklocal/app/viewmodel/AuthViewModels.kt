package cl.stocklocal.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.stocklocal.app.domain.model.Role
import cl.stocklocal.app.domain.model.Session
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.domain.repository.AuthRepository
import cl.stocklocal.app.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- Sesión global
sealed interface SessionState {
    data object Loading : SessionState
    data class Ready(val session: Session?) : SessionState
}

class SessionViewModel(private val repo: AuthRepository) : ViewModel() {
    val state: StateFlow<SessionState> = repo.session
        .map<Session?, SessionState> { SessionState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }
}

// ---------------------------------------------------------------- Login
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class LoginViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, error = null) }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        val emailError = Validators.email(current.email)
        val passwordError = Validators.loginPassword(current.password)
        if (!Validators.allValid(emailError, passwordError)) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            // Si el login funciona, el repositorio guarda la sesión y la navegación reacciona sola.
            runCatchingApp { repo.login(current.email, current.password) }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }
}

// ---------------------------------------------------------------- Registro
data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class RegisterViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNameChange(v: String) = _state.update { it.copy(name = v, nameError = null, error = null) }
    fun onEmailChange(v: String) = _state.update { it.copy(email = v, emailError = null, error = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, passwordError = null, error = null) }
    fun onConfirmChange(v: String) = _state.update { it.copy(confirm = v, confirmError = null, error = null) }

    fun submit() {
        val s = _state.value
        if (s.loading) return
        val nameError = Validators.personName(s.name)
        val emailError = Validators.email(s.email)
        val passwordError = Validators.newPassword(s.password)
        val confirmError = Validators.confirmPassword(s.password, s.confirm)
        if (!Validators.allValid(nameError, emailError, passwordError, confirmError)) {
            _state.update {
                it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError, confirmError = confirmError)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { repo.register(s.name, s.email, s.password) }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }
}

// ---------------------------------------------------------------- Recuperar contraseña
enum class RecoverStep { EMAIL, CODE, DONE }

data class RecoverUiState(
    val step: RecoverStep = RecoverStep.EMAIL,
    val email: String = "",
    val code: String = "",
    val newPassword: String = "",
    val confirm: String = "",
    val emailError: String? = null,
    val codeError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    /** Solo modo demo: el servidor devuelve el código porque no envía correos reales. */
    val demoCode: String? = null
)

class RecoverViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RecoverUiState())
    val state: StateFlow<RecoverUiState> = _state.asStateFlow()

    fun onEmailChange(v: String) = _state.update { it.copy(email = v, emailError = null, error = null) }
    fun onCodeChange(v: String) = _state.update { it.copy(code = v.filter(Char::isDigit).take(6), codeError = null, error = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(newPassword = v, passwordError = null, error = null) }
    fun onConfirmChange(v: String) = _state.update { it.copy(confirm = v, confirmError = null, error = null) }

    fun requestCode() {
        val s = _state.value
        if (s.loading) return
        val emailError = Validators.email(s.email)
        if (emailError != null) {
            _state.update { it.copy(emailError = emailError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { repo.requestRecovery(s.email) }
                .onSuccess { info ->
                    _state.update { it.copy(step = RecoverStep.CODE, info = info.message, demoCode = info.demoCode) }
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }

    fun resetPassword() {
        val s = _state.value
        if (s.loading) return
        val codeError = Validators.recoveryCode(s.code)
        val passwordError = Validators.newPassword(s.newPassword)
        val confirmError = Validators.confirmPassword(s.newPassword, s.confirm)
        if (!Validators.allValid(codeError, passwordError, confirmError)) {
            _state.update { it.copy(codeError = codeError, passwordError = passwordError, confirmError = confirmError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { repo.resetPassword(s.email, s.code, s.newPassword) }
                .onSuccess { _state.update { it.copy(step = RecoverStep.DONE) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }
}

// ---------------------------------------------------------------- Perfil
data class ProfileUiState(
    val user: User? = null,
    val name: String = "",
    val phone: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val saving: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class ProfileViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.session.first { it != null }?.let { session ->
                _state.update {
                    it.copy(user = session.user, name = session.user.name, phone = session.user.phone.orEmpty())
                }
            }
        }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v, nameError = null, message = null, error = null) }
    fun onPhoneChange(v: String) = _state.update { it.copy(phone = v, phoneError = null, message = null, error = null) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val nameError = Validators.personName(s.name)
        val phoneError = Validators.optionalPhone(s.phone)
        if (!Validators.allValid(nameError, phoneError)) {
            _state.update { it.copy(nameError = nameError, phoneError = phoneError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, message = null, error = null) }
            runCatchingApp { repo.updateProfile(s.name, s.phone) }
                .onSuccess { user ->
                    _state.update {
                        it.copy(user = user, name = user.name, phone = user.phone.orEmpty(), message = "Perfil actualizado")
                    }
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(saving = false) }
        }
    }
}

// ---------------------------------------------------------------- Usuarios (solo administrador)
data class UsersUiState(
    val users: List<User> = emptyList(),
    val currentUserId: Long? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class UsersViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(UsersUiState())
    val state: StateFlow<UsersUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.session.first { it != null }?.let { s -> _state.update { it.copy(currentUserId = s.user.id) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { repo.users() }
                .onSuccess { list -> _state.update { it.copy(users = list) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
            _state.update { it.copy(loading = false) }
        }
    }

    fun changeRole(user: User, role: Role) {
        if (user.role == role) return
        viewModelScope.launch {
            runCatchingApp { repo.changeRole(user.id, role) }
                .onSuccess { updated ->
                    _state.update { st ->
                        st.copy(
                            users = st.users.map { if (it.id == updated.id) updated else it },
                            message = "${updated.name} ahora es ${updated.role.label}",
                            error = null
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage(), message = null) } }
        }
    }

    fun delete(user: User) {
        viewModelScope.launch {
            runCatchingApp { repo.deleteUser(user.id) }
                .onSuccess {
                    _state.update { st ->
                        st.copy(users = st.users.filterNot { it.id == user.id }, message = "Usuario eliminado", error = null)
                    }
                }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage(), message = null) } }
        }
    }

    fun clearMessages() = _state.update { it.copy(message = null, error = null) }
}
