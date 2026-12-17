package cl.stocklocal.app.domain

import cl.stocklocal.app.domain.validation.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    // ----- correo
    @Test fun email_valid() = assertNull(Validators.email("ana@correo.cl"))
    @Test fun email_validWithSpaces() = assertNull(Validators.email("  ana.perez+x@mi-tienda.com "))
    @Test fun email_blank() = assertEquals("El correo es obligatorio", Validators.email("  "))
    @Test fun email_missingAt() = assertNotNull(Validators.email("ana.correo.cl"))
    @Test fun email_missingDomain() = assertNotNull(Validators.email("ana@"))

    // ----- contraseñas
    @Test fun loginPassword_empty() = assertNotNull(Validators.loginPassword(""))
    @Test fun loginPassword_any() = assertNull(Validators.loginPassword("x"))
    @Test fun newPassword_valid() = assertNull(Validators.newPassword("Clave1234"))
    @Test fun newPassword_short() = assertEquals("Mínimo 8 caracteres", Validators.newPassword("Ab1"))
    @Test fun newPassword_noDigit() = assertEquals("Debe incluir al menos un número", Validators.newPassword("SoloLetras"))
    @Test fun newPassword_noLetter() = assertEquals("Debe incluir al menos una letra", Validators.newPassword("12345678"))
    @Test fun newPassword_empty() = assertNotNull(Validators.newPassword(""))
    @Test fun newPassword_tooLong() = assertNotNull(Validators.newPassword("a1".repeat(40)))
    @Test fun confirmPassword_match() = assertNull(Validators.confirmPassword("Clave1234", "Clave1234"))
    @Test fun confirmPassword_mismatch() = assertEquals("Las contraseñas no coinciden", Validators.confirmPassword("Clave1234", "Otra1234"))
    @Test fun confirmPassword_empty() = assertNotNull(Validators.confirmPassword("Clave1234", ""))

    // ----- nombres y teléfonos
    @Test fun personName_valid() = assertNull(Validators.personName("María José"))
    @Test fun personName_empty() = assertNotNull(Validators.personName(" "))
    @Test fun personName_short() = assertNotNull(Validators.personName("Al"))
    @Test fun personName_withDigits() = assertNotNull(Validators.personName("Ana 2"))
    @Test fun personName_tooLong() = assertNotNull(Validators.personName("a".repeat(81)))
    @Test fun optionalPhone_blankIsValid() = assertNull(Validators.optionalPhone(""))
    @Test fun optionalPhone_valid() = assertNull(Validators.optionalPhone("+56 9 1234 5678"))
    @Test fun optionalPhone_invalid() = assertNotNull(Validators.optionalPhone("123"))
    @Test fun phone_required() = assertNotNull(Validators.phone(""))
    @Test fun phone_valid() = assertNull(Validators.phone("912345678"))
    @Test fun phone_invalidChars() = assertNotNull(Validators.phone("abc12345"))

    // ----- código de recuperación
    @Test fun recoveryCode_valid() = assertNull(Validators.recoveryCode("123456"))
    @Test fun recoveryCode_empty() = assertNotNull(Validators.recoveryCode(""))
    @Test fun recoveryCode_wrongLength() = assertNotNull(Validators.recoveryCode("1234"))
    @Test fun recoveryCode_letters() = assertNotNull(Validators.recoveryCode("12345a"))

    // ----- productos
    @Test fun sku_valid() = assertNull(Validators.sku("ABR-001"))
    @Test fun sku_empty() = assertNotNull(Validators.sku(""))
    @Test fun sku_invalidChars() = assertNotNull(Validators.sku("AB C!"))
    @Test fun sku_tooShort() = assertNotNull(Validators.sku("AB"))
    @Test fun productName_valid() = assertNull(Validators.productName("Arroz"))
    @Test fun productName_empty() = assertNotNull(Validators.productName(""))
    @Test fun productName_tooLong() = assertNotNull(Validators.productName("x".repeat(101)))
    @Test fun maxLength_ok() = assertNull(Validators.maxLength("abc", 3))
    @Test fun maxLength_exceeded() = assertEquals("Máximo 3 caracteres", Validators.maxLength("abcd", 3))
    @Test fun required_blank() = assertEquals("La categoría es obligatorio", Validators.required("", "La categoría"))
    @Test fun required_ok() = assertNull(Validators.required("Abarrotes", "La categoría"))

    // ----- números
    @Test fun nonNegativeInt_valid() = assertNull(Validators.nonNegativeInt("0", "El stock"))
    @Test fun nonNegativeInt_empty() = assertNotNull(Validators.nonNegativeInt("", "El stock"))
    @Test fun nonNegativeInt_notNumber() = assertEquals("El stock debe ser un número entero", Validators.nonNegativeInt("1,5", "El stock"))
    @Test fun nonNegativeInt_negative() = assertEquals("El stock no puede ser negativo", Validators.nonNegativeInt("-3", "El stock"))
    @Test fun nonNegativeInt_tooHigh() = assertNotNull(Validators.nonNegativeInt("999999999", "El stock", 1000))
    @Test fun positiveInt_zero() = assertEquals("La cantidad debe ser mayor a cero", Validators.positiveInt("0", "La cantidad"))
    @Test fun positiveInt_ok() = assertNull(Validators.positiveInt("5", "La cantidad"))
    @Test fun positiveInt_invalid() = assertNotNull(Validators.positiveInt("x", "La cantidad"))

    // ----- dirección
    @Test fun address_valid() = assertNull(Validators.address("Av. Libertad 123"))
    @Test fun address_empty() = assertNotNull(Validators.address(""))
    @Test fun address_short() = assertNotNull(Validators.address("abc"))
    @Test fun address_tooLong() = assertNotNull(Validators.address("a".repeat(201)))

    @Test
    fun allValid_detectsErrors() {
        assertTrue(Validators.allValid(null, null))
        assertFalse(Validators.allValid(null, "error"))
    }
}
