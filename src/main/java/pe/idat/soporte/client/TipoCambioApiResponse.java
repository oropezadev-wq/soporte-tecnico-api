package pe.idat.soporte.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import pe.idat.soporte.exception.TipoCambioNoDisponibleException;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Parte del JSON de la API de tipo de cambio que usa la aplicación. Ejemplo:
 * <pre>{"result":"success","base_code":"USD","time_last_update_utc":"...","rates":{"PEN":3.47,"EUR":0.91}}</pre>
 * {@code rates} se repite como moneda → valor, por eso es un Map. Los demás campos se ignoran.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TipoCambioApiResponse(
        String result,
        @JsonProperty("base_code") String baseCode,
        @JsonProperty("time_last_update_utc") String actualizado,
        Map<String, BigDecimal> rates
) {

    /** Cuántas unidades de {@code moneda} vale 1 dólar. */
    public BigDecimal valorDe(String moneda) {
        if (!"success".equals(result) || rates == null) {
            throw new TipoCambioNoDisponibleException("La API de tipo de cambio respondió sin éxito");
        }
        BigDecimal valor = rates.get(moneda);
        if (valor == null || valor.signum() <= 0) {
            throw new TipoCambioNoDisponibleException("La API de tipo de cambio no trae la moneda " + moneda);
        }
        return valor;
    }
}
