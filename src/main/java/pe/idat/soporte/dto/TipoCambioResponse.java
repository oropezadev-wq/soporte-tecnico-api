package pe.idat.soporte.dto;

import java.math.BigDecimal;

/** Tipo de cambio del día: 1 {@code monedaBase} = {@code valor} {@code moneda}. */
public record TipoCambioResponse(String monedaBase, String moneda, BigDecimal valor, String cliente) {
}
