package pe.idat.soporte.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import pe.idat.soporte.config.AppProperties;
import pe.idat.soporte.exception.TipoCambioNoDisponibleException;
import reactor.util.retry.Retry;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Cliente reactivo con límite de tiempo y reintentos: si la API externa se cae un momento, vuelve
 * a intentar antes de rendirse. Pensado para mucho tráfico ({@code app.tipo-cambio.cliente=webclient}).
 */
@Component
@ConditionalOnProperty(name = "app.tipo-cambio.cliente", havingValue = "webclient")
public class WebClientTipoCambioCliente implements TipoCambioCliente {

    /** Espera antes del primer reintento; cada reintento espera el doble que el anterior. */
    private static final Duration ESPERA_INICIAL = Duration.ofMillis(300);

    private final WebClient webClient;
    private final AppProperties.TipoCambio config;

    public WebClientTipoCambioCliente(WebClient.Builder builder, AppProperties props) {
        this.webClient = builder.build();
        this.config = props.tipoCambio();
    }

    @Override
    public BigDecimal solesPorDolar() {
        TipoCambioApiResponse respuesta;
        try {
            respuesta = webClient.get()
                    .uri(config.url())
                    .retrieve()
                    .bodyToMono(TipoCambioApiResponse.class)
                    .timeout(Duration.ofSeconds(config.timeoutSegundos()))
                    // Un error 4xx (URL mal escrita) no se arregla reintentando; un 5xx o un timeout sí puede
                    .retryWhen(Retry.backoff(config.reintentos(), ESPERA_INICIAL).filter(this::valeReintentar))
                    .block();
        } catch (RuntimeException e) {
            throw new TipoCambioNoDisponibleException("No se pudo consultar el tipo de cambio", e);
        }
        if (respuesta == null) {
            throw new TipoCambioNoDisponibleException("La API de tipo de cambio respondió vacío");
        }
        return respuesta.valorDe(config.moneda());
    }

    private boolean valeReintentar(Throwable error) {
        return !(error instanceof WebClientResponseException e && e.getStatusCode().is4xxClientError());
    }

    @Override
    public String nombre() {
        return "WebClient";
    }
}
