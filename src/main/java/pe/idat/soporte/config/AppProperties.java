package pe.idat.soporte.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Propiedades propias de la aplicación, leídas de application.properties con el prefijo {@code app}.
 * Por ejemplo, {@code app.jwt.expiration-minutes} llega a {@code jwt().expirationMinutes()}.
 * Si falta un valor obligatorio o no es válido, la aplicación no arranca y dice cuál es.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Cors cors,
        @Valid @NotNull TipoCambio tipoCambio,
        @Valid @NotNull Admin admin
) {

    /** Clave para firmar los tokens (la firma HMAC-SHA exige al menos 32 bytes) y su duración. */
    public record Jwt(
            @NotBlank @Size(min = 32, message = "debe tener al menos 32 caracteres") String secret,
            @Positive long expirationMinutes
    ) {
    }

    /** Orígenes (frontends) que pueden llamar a la API desde el navegador. */
    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    /** API externa de tipo de cambio y el cliente HTTP con el que se consulta. */
    public record TipoCambio(
            @NotBlank String url,
            @NotBlank String moneda,
            @NotNull ClienteHttp cliente,
            @Positive int timeoutSegundos,
            @PositiveOrZero int reintentos
    ) {
    }

    /** Usuario administrador con el que se inicia sesión. */
    public record Admin(
            @NotBlank String username,
            @NotBlank String password,
            @Email String email
    ) {
    }

    /** RESTTEMPLATE: bloqueante, para pocas llamadas. WEBCLIENT: reactivo, con timeout y reintentos. */
    public enum ClienteHttp {
        RESTTEMPLATE, WEBCLIENT
    }
}
