package cl.stocklocal.app.viewmodel

import cl.stocklocal.app.Fixtures
import cl.stocklocal.app.MainDispatcherRule
import cl.stocklocal.app.domain.model.AdminRole
import cl.stocklocal.app.domain.model.ApiError
import cl.stocklocal.app.domain.model.CourierRole
import cl.stocklocal.app.domain.model.NetworkException
import cl.stocklocal.app.domain.model.RecoveryInfo
import cl.stocklocal.app.domain.model.User
import cl.stocklocal.app.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()

    @Test
    fun invalidFields_showErrorsAndDoNotCallRepository() = runTest {
        val vm = LoginViewModel(repo)
        vm.submit()
        val s = vm.state.value
        assertNotNull(s.emailError)
        assertNotNull(s.passwordError)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test
    fun typingClearsTheFieldError() = runTest {
        val vm = LoginViewModel(repo)
        vm.submit()
        vm.onEmailChange("a@b.cl")
        assertNull(vm.state.value.emailError)
    }

    @Test
    fun success_callsRepositoryAndStopsLoading() = runTest {
        coEvery { repo.login("ana@correo.cl", "Clave1234") } returns Fixtures.sales
        val vm = LoginViewModel(repo)
        vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("Clave1234")
        vm.submit()
        coVerify(exactly = 1) { repo.login("ana@correo.cl", "Clave1234") }
        assertFalse(vm.state.value.loading)
        assertNull(vm.state.value.error)
    }

    @Test
    fun apiError_isShownToTheUser() = runTest {
        coEvery { repo.login(any(), any()) } throws ApiError(401, "Correo o contraseña incorrectos")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("mala")
        vm.submit()
        assertEquals("Correo o contraseña incorrectos", vm.state.value.error)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun networkError_isShownToTheUser() = runTest {
        coEvery { repo.login(any(), any()) } throws NetworkException("Sin conexión")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("x")
        vm.submit()
        assertEquals("Sin conexión", vm.state.value.error)
    }

    @Test
    fun unexpectedError_getsGenericMessage() = runTest {
        coEvery { repo.login(any(), any()) } throws IllegalStateException("boom")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("x")
        vm.submit()
        assertEquals("Ocurrió un error inesperado. Intenta nuevamente.", vm.state.value.error)
    }
}

class RegisterViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()

    @Test
    fun emptyForm_showsAllErrors() = runTest {
        val vm = RegisterViewModel(repo)
        vm.submit()
        val s = vm.state.value
        assertNotNull(s.nameError); assertNotNull(s.emailError); assertNotNull(s.passwordError); assertNotNull(s.confirmError)
    }

    @Test
    fun passwordMismatch_isRejected() = runTest {
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Ana Pérez"); vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("Clave1234"); vm.onConfirmChange("Otra1234")
        vm.submit()
        assertEquals("Las contraseñas no coinciden", vm.state.value.confirmError)
        coVerify(exactly = 0) { repo.register(any(), any(), any()) }
    }

    @Test
    fun weakPassword_isRejected() = runTest {
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Ana Pérez"); vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("abc"); vm.onConfirmChange("abc")
        vm.submit()
        assertNotNull(vm.state.value.passwordError)
    }

    @Test
    fun validForm_registers() = runTest {
        coEvery { repo.register("Ana Pérez", "ana@correo.cl", "Clave1234") } returns Fixtures.sales
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Ana Pérez"); vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("Clave1234"); vm.onConfirmChange("Clave1234")
        vm.submit()
        coVerify(exactly = 1) { repo.register("Ana Pérez", "ana@correo.cl", "Clave1234") }
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun duplicatedEmail_showsServerMessage() = runTest {
        coEvery { repo.register(any(), any(), any()) } throws ApiError(409, "Ya existe una cuenta con ese correo")
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Ana Pérez"); vm.onEmailChange("ana@correo.cl")
        vm.onPasswordChange("Clave1234"); vm.onConfirmChange("Clave1234")
        vm.submit()
        assertEquals("Ya existe una cuenta con ese correo", vm.state.value.error)
    }
}

class RecoverViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()

    @Test
    fun invalidEmail_staysOnFirstStep() = runTest {
        val vm = RecoverViewModel(repo)
        vm.onEmailChange("no-es-correo")
        vm.requestCode()
        assertEquals(RecoverStep.EMAIL, vm.state.value.step)
        assertNotNull(vm.state.value.emailError)
    }

    @Test
    fun requestCode_movesToCodeStepAndKeepsDemoCode() = runTest {
        coEvery { repo.requestRecovery("ana@correo.cl") } returns RecoveryInfo("Revisa tu correo", "123456")
        val vm = RecoverViewModel(repo)
        vm.onEmailChange("ana@correo.cl")
        vm.requestCode()
        assertEquals(RecoverStep.CODE, vm.state.value.step)
        assertEquals("123456", vm.state.value.demoCode)
    }

    @Test
    fun codeInput_keepsOnlySixDigits() = runTest {
        val vm = RecoverViewModel(repo)
        vm.onCodeChange("12a3456789")
        assertEquals("123456", vm.state.value.code)
    }

    @Test
    fun resetPassword_validatesAndFinishes() = runTest {
        coEvery { repo.requestRecovery(any()) } returns RecoveryInfo("ok", null)
        coEvery { repo.resetPassword("ana@correo.cl", "123456", "Nueva1234") } returns Unit
        val vm = RecoverViewModel(repo)
        vm.onEmailChange("ana@correo.cl"); vm.requestCode()
        vm.resetPassword() // vacío: debe fallar validación
        assertNotNull(vm.state.value.codeError)
        vm.onCodeChange("123456"); vm.onPasswordChange("Nueva1234"); vm.onConfirmChange("Nueva1234")
        vm.resetPassword()
        assertEquals(RecoverStep.DONE, vm.state.value.step)
    }

    @Test
    fun resetPassword_wrongCode_showsError() = runTest {
        coEvery { repo.requestRecovery(any()) } returns RecoveryInfo("ok", null)
        coEvery { repo.resetPassword(any(), any(), any()) } throws ApiError(400, "Código inválido o expirado")
        val vm = RecoverViewModel(repo)
        vm.onEmailChange("ana@correo.cl"); vm.requestCode()
        vm.onCodeChange("000000"); vm.onPasswordChange("Nueva1234"); vm.onConfirmChange("Nueva1234")
        vm.resetPassword()
        assertEquals(RecoverStep.CODE, vm.state.value.step)
        assertEquals("Código inválido o expirado", vm.state.value.error)
    }
}

class ProfileViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()

    @Test
    fun loadsUserFromSession() = runTest {
        every { repo.session } returns flowOf(Fixtures.sales)
        val vm = ProfileViewModel(repo)
        assertEquals("Ana Pérez", vm.state.value.name)
        assertEquals("912345678", vm.state.value.phone)
    }

    @Test
    fun invalidName_blocksSave() = runTest {
        every { repo.session } returns flowOf(Fixtures.sales)
        val vm = ProfileViewModel(repo)
        vm.onNameChange("A1")
        vm.save()
        assertNotNull(vm.state.value.nameError)
        coVerify(exactly = 0) { repo.updateProfile(any(), any()) }
    }

    @Test
    fun invalidPhone_blocksSave() = runTest {
        every { repo.session } returns flowOf(Fixtures.sales)
        val vm = ProfileViewModel(repo)
        vm.onPhoneChange("12")
        vm.save()
        assertNotNull(vm.state.value.phoneError)
    }

    @Test
    fun save_updatesProfileAndShowsMessage() = runTest {
        every { repo.session } returns flowOf(Fixtures.sales)
        val updated = User(2, "Ana María", "ana@correo.cl", "987654321", Fixtures.sales.user.role)
        coEvery { repo.updateProfile("Ana María", "987654321") } returns updated
        val vm = ProfileViewModel(repo)
        vm.onNameChange("Ana María"); vm.onPhoneChange("987654321")
        vm.save()
        assertEquals("Perfil actualizado", vm.state.value.message)
        assertEquals("Ana María", vm.state.value.user?.name)
    }

    @Test
    fun save_failureShowsError() = runTest {
        every { repo.session } returns flowOf(Fixtures.sales)
        coEvery { repo.updateProfile(any(), any()) } throws NetworkException("Sin conexión")
        val vm = ProfileViewModel(repo)
        vm.save()
        assertEquals("Sin conexión", vm.state.value.error)
        assertFalse(vm.state.value.saving)
    }
}

class UsersViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()
    private val ana = User(2, "Ana", "ana@correo.cl", null, Fixtures.sales.user.role)
    private val luis = User(3, "Luis", "luis@correo.cl", null, Fixtures.warehouse.user.role)

    private fun vm(): UsersViewModel {
        every { repo.session } returns flowOf(Fixtures.admin)
        coEvery { repo.users() } returns listOf(ana, luis)
        return UsersViewModel(repo)
    }

    @Test
    fun loadsUsers() = runTest {
        val vm = vm()
        assertEquals(2, vm.state.value.users.size)
        assertEquals(1L, vm.state.value.currentUserId)
    }

    @Test
    fun changeRole_updatesList() = runTest {
        val vm = vm()
        coEvery { repo.changeRole(2, CourierRole) } returns ana.copy(role = CourierRole)
        vm.changeRole(ana, CourierRole)
        assertEquals(CourierRole, vm.state.value.users.first { it.id == 2L }.role)
        assertTrue(vm.state.value.message!!.contains("Repartidor"))
    }

    @Test
    fun changeRole_sameRole_doesNothing() = runTest {
        val vm = vm()
        vm.changeRole(ana, ana.role)
        coVerify(exactly = 0) { repo.changeRole(any(), any()) }
    }

    @Test
    fun changeRole_failureShowsError() = runTest {
        val vm = vm()
        coEvery { repo.changeRole(any(), any()) } throws ApiError(400, "No puedes cambiar tu propio rol")
        vm.changeRole(ana, AdminRole)
        assertEquals("No puedes cambiar tu propio rol", vm.state.value.error)
    }

    @Test
    fun delete_removesUser() = runTest {
        val vm = vm()
        coEvery { repo.deleteUser(3) } returns Unit
        vm.delete(luis)
        assertEquals(listOf(2L), vm.state.value.users.map { it.id })
        assertEquals("Usuario eliminado", vm.state.value.message)
    }

    @Test
    fun loadFailure_showsError() = runTest {
        every { repo.session } returns flowOf(Fixtures.admin)
        coEvery { repo.users() } throws NetworkException("Sin conexión")
        val vm = UsersViewModel(repo)
        assertEquals("Sin conexión", vm.state.value.error)
    }

    @Test
    fun clearMessages() = runTest {
        val vm = vm()
        coEvery { repo.deleteUser(any()) } returns Unit
        vm.delete(luis)
        vm.clearMessages()
        assertNull(vm.state.value.message)
    }
}

class SessionViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = mockk<AuthRepository>()

    @Test
    fun emitsReadyWithSession() = runTest {
        every { repo.session } returns MutableStateFlow(Fixtures.admin)
        val vm = SessionViewModel(repo)
        val state = vm.state.value
        assertTrue(state is SessionState.Ready)
        assertEquals(Fixtures.admin, (state as SessionState.Ready).session)
    }

    @Test
    fun logout_callsRepository() = runTest {
        every { repo.session } returns flowOf(null)
        coEvery { repo.logout() } returns Unit
        val vm = SessionViewModel(repo)
        vm.logout()
        coVerify(exactly = 1) { repo.logout() }
    }
}
