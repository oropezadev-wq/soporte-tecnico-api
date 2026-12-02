package pe.idat.soporte.client;

import java.math.BigDecimal;

/**
 * Consulta el tipo de cambio en una API externa. Hay dos implementaciones y se elige una con
 * {@code app.tipo-cambio.cliente}: {@link RestTemplateTipoCambioCliente} o {@link WebClientTipoCambioCliente}.
 */
public interface TipoCambioCliente {

    /**
     * Cuántos soles (o la moneda de {@code app.tipo-cambio.moneda}) vale 1 dólar hoy.
     *
     * @throws pe.idat.soporte.exception.TipoCambioNoDisponibleException si la API no responde o falla
     */
    BigDecimal solesPorDolar();

    /** Nombre del cliente HTTP, para mostrar cuál respondió. */
    String nombre();
}
