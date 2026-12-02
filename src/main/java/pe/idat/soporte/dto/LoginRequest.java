package pe.idat.soporte.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Usuario y clave para iniciar sesión. */
public record LoginRequest(
        @Schema(example = "admin")
        @NotBlank(message = "El usuario es obligatorio")
        String username,

        @Schema(example = "admin")
        @NotBlank(message = "La clave es obligatoria")
        String password
) {
}
