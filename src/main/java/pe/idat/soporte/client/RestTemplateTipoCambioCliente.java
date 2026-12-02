package pe.idat.soporte.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import pe.idat.soporte.config.AppProperties;
import pe.idat.soporte.exception.TipoCambioNoDisponibleException;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Cliente bloqueante: el hilo espera la respuesta de la API. Sencillo y suficiente para pocas
 * llamadas. Es el cliente por defecto ({@code app.tipo-cambio.cliente=resttemplate}).
 */
@Component
@ConditionalOnProperty(name = "app.tipo-cambio.cliente", havingValue = "resttemplate", matchIfMissing = true)
public class RestTemplateTipoCambioCliente implements TipoCambioCliente {

    private final RestTemplate restTemplate;
    private final AppProperties.TipoCambio config;

    public RestTemplateTipoCambioCliente(AppProperties props) {
        this.config = props.tipoCambio();
        // Sin límite de tiempo, una API caída dejaría la petición colgada
        Duration limite = Duration.ofSeconds(config.timeoutSegundos());
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(limite);
        fabrica.setReadTimeout(limite);
        this.restTemplate = new RestTemplate(fabrica);
    }

    @Override
    public BigDecimal solesPorDolar() {
        TipoCambioApiResponse respuesta;
        try {
            respuesta = restTemplate.getForObject(config.url(), TipoCambioApiResponse.class);
        } catch (RestClientException e) {
            throw new TipoCambioNoDisponibleException("No se pudo consultar el tipo de cambio", e);
        }
        if (respuesta == null) {
            throw new TipoCambioNoDisponibleException("La API de tipo de cambio respondió vacío");
        }
        return respuesta.valorDe(config.moneda());
    }

    @Override
    public String nombre() {
        return "RestTemplate";
    }
}
