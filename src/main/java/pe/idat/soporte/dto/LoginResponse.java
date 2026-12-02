package pe.idat.soporte.dto;

/**
 * Token para las siguientes peticiones: se envía en el encabezado {@code Authorization: Bearer <token>}.
 */
public record LoginResponse(String token, String tipo, long expiraEnMinutos) {
}
