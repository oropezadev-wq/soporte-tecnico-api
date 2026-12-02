package pe.idat.soporte.dto;

import java.math.BigDecimal;

/** Costo de una solicitud en soles y su equivalente en dólares al tipo de cambio del día. */
public record CostoDolaresResponse(
        Long solicitudId,
        BigDecimal costoSoles,
        BigDecimal tipoCambio,
        BigDecimal costoDolares,
        String cliente
) {
}
