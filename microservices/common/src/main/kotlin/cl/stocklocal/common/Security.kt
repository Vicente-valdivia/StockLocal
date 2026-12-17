package cl.stocklocal.common

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.MethodParameter
import org.springframework.http.HttpStatus
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.context.request.RequestAttributes
import org.springframework.web.method.HandlerMethod
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.security.MessageDigest
import java.time.Instant
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Roles de negocio compartidos por todos los microservicios. */
enum class Role { ADMIN, BODEGUERO, VENDEDOR, REPARTIDOR }

/** Usuario autenticado extraído del token. */
data class AuthUser(val id: Long, val name: String, val role: Role)

/**
 * Marca un endpoint (o un controlador) como protegido.
 * Sin roles = cualquier usuario autenticado. Con roles = solo esos roles.
 * Un endpoint sin esta anotación es público.
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class RequireRoles(vararg val roles: Role)

/** Token JWT (HS256) implementado con la librería estándar de Java, sin dependencias extra. */
class JwtService(private val secret: String, private val ttlSeconds: Long) {
    private val mapper = jacksonObjectMapper()
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun create(user: AuthUser): String {
        val header = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = encoder.encodeToString(
            mapper.writeValueAsBytes(
                mapOf(
                    "sub" to user.id,
                    "name" to user.name,
                    "role" to user.role.name,
                    "exp" to Instant.now().epochSecond + ttlSeconds
                )
            )
        )
        val unsigned = "$header.$payload"
        return "$unsigned.${sign(unsigned)}"
    }

    fun parse(token: String): AuthUser? {
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return null
            val expected = sign("${parts[0]}.${parts[1]}")
            if (!MessageDigest.isEqual(expected.toByteArray(), parts[2].toByteArray())) return null
            val claims: Map<String, Any?> = mapper.readValue(decoder.decode(parts[1]))
            val exp = (claims["exp"] as Number).toLong()
            if (exp < Instant.now().epochSecond) return null
            AuthUser(
                id = (claims["sub"] as Number).toLong(),
                name = claims["name"] as String,
                role = Role.valueOf(claims["role"] as String)
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun sign(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(), "HmacSHA256"))
        return encoder.encodeToString(mac.doFinal(data.toByteArray()))
    }
}

const val AUTH_USER_ATTR = "stocklocal.authUser"
const val AUTH_TOKEN_ATTR = "stocklocal.authToken"

class AuthInterceptor(private val jwt: JwtService) : HandlerInterceptor {
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        if (handler !is HandlerMethod) return true
        val rule = handler.getMethodAnnotation(RequireRoles::class.java)
            ?: handler.beanType.getAnnotation(RequireRoles::class.java)
            ?: return true

        val header = request.getHeader("Authorization")
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Falta el token de autenticación")
        val token = header.removePrefix("Bearer ").trim()
        val user = jwt.parse(token)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Token inválido o expirado")
        if (rule.roles.isNotEmpty() && user.role !in rule.roles) {
            throw ApiException(HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para esta acción")
        }
        request.setAttribute(AUTH_USER_ATTR, user)
        request.setAttribute(AUTH_TOKEN_ATTR, token)
        return true
    }
}

/** Permite recibir `user: AuthUser` directamente en los métodos del controlador. */
class AuthUserResolver : HandlerMethodArgumentResolver {
    override fun supportsParameter(parameter: MethodParameter): Boolean =
        parameter.parameterType == AuthUser::class.java

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?
    ): Any? = webRequest.getAttribute(AUTH_USER_ATTR, RequestAttributes.SCOPE_REQUEST)
}

@Configuration
class SecurityConfig(
    @Value("\${stocklocal.jwt.secret}") secret: String,
    @Value("\${stocklocal.jwt.ttl-seconds:86400}") ttlSeconds: Long
) : WebMvcConfigurer {

    private val jwt = JwtService(secret, ttlSeconds)

    @Bean
    fun jwtService(): JwtService = jwt

    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(AuthInterceptor(jwt))
    }

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(AuthUserResolver())
    }
}
