package cl.stocklocal.app.domain.validation

/**
 * Validaciones de formularios: funciones puras, sin dependencias de Android ni de la UI.
 * Cada función devuelve el mensaje de error, o `null` si el valor es válido.
 */
object Validators {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_REGEX = Regex("^\\+?[0-9 ]{8,15}$")
    private val SKU_REGEX = Regex("^[A-Za-z0-9-]{3,30}$")

    fun required(value: String, field: String): String? =
        if (value.isBlank()) "$field es obligatorio" else null

    fun email(value: String): String? = when {
        value.isBlank() -> "El correo es obligatorio"
        !EMAIL_REGEX.matches(value.trim()) -> "Ingresa un correo válido"
        else -> null
    }

    /** Login: solo exige que no esté vacía (las reglas de fortaleza aplican al crear/cambiar). */
    fun loginPassword(value: String): String? =
        if (value.isEmpty()) "La contraseña es obligatoria" else null

    fun newPassword(value: String): String? = when {
        value.isEmpty() -> "La contraseña es obligatoria"
        value.length < 8 -> "Mínimo 8 caracteres"
        value.length > 64 -> "Máximo 64 caracteres"
        value.none { it.isLetter() } -> "Debe incluir al menos una letra"
        value.none { it.isDigit() } -> "Debe incluir al menos un número"
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Confirma tu contraseña"
        password != confirm -> "Las contraseñas no coinciden"
        else -> null
    }

    fun personName(value: String): String? {
        val v = value.trim()
        return when {
            v.isEmpty() -> "El nombre es obligatorio"
            v.length < 3 -> "Mínimo 3 caracteres"
            v.length > 80 -> "Máximo 80 caracteres"
            v.any { it.isDigit() } -> "El nombre no puede contener números"
            else -> null
        }
    }

    /** Teléfono opcional: vacío es válido. */
    fun optionalPhone(value: String): String? =
        if (value.isBlank() || PHONE_REGEX.matches(value.trim())) null else "Teléfono inválido (8 a 15 dígitos)"

    fun phone(value: String): String? = when {
        value.isBlank() -> "El teléfono es obligatorio"
        !PHONE_REGEX.matches(value.trim()) -> "Teléfono inválido (8 a 15 dígitos)"
        else -> null
    }

    fun recoveryCode(value: String): String? = when {
        value.isBlank() -> "Ingresa el código"
        !value.trim().matches(Regex("^[0-9]{6}$")) -> "El código tiene 6 dígitos"
        else -> null
    }

    fun sku(value: String): String? = when {
        value.isBlank() -> "El SKU es obligatorio"
        !SKU_REGEX.matches(value.trim()) -> "3 a 30 caracteres: letras, números y guiones"
        else -> null
    }

    fun productName(value: String): String? = when {
        value.isBlank() -> "El nombre es obligatorio"
        value.trim().length > 100 -> "Máximo 100 caracteres"
        else -> null
    }

    fun maxLength(value: String, max: Int): String? =
        if (value.length > max) "Máximo $max caracteres" else null

    /** Entero no negativo en texto (precio, stock, etc.). */
    fun nonNegativeInt(value: String, field: String, max: Int = 100_000_000): String? {
        if (value.isBlank()) return "$field es obligatorio"
        val n = value.trim().toIntOrNull() ?: return "$field debe ser un número entero"
        return when {
            n < 0 -> "$field no puede ser negativo"
            n > max -> "$field es demasiado alto"
            else -> null
        }
    }

    fun positiveInt(value: String, field: String): String? {
        val base = nonNegativeInt(value, field)
        if (base != null) return base
        return if (value.trim().toInt() == 0) "$field debe ser mayor a cero" else null
    }

    fun address(value: String): String? = when {
        value.isBlank() -> "La dirección es obligatoria"
        value.trim().length < 5 -> "Ingresa una dirección más completa"
        value.length > 200 -> "Máximo 200 caracteres"
        else -> null
    }

    /** `true` si todos los mensajes son nulos. */
    fun allValid(vararg errors: String?): Boolean = errors.all { it == null }
}
