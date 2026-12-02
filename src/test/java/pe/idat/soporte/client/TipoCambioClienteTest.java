package pe.idat.soporte.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import pe.idat.soporte.config.AppProperties;
import pe.idat.soporte.exception.TipoCambioNoDisponibleException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Prueba los dos clientes contra un servidor HTTP local que imita la API de tipo de cambio,
 * para no depender de internet. Cada prueba define qué responde el servidor en cada llamada.
 */
class TipoCambioClienteTest {

    private static final String JSON_OK = """
            {"result":"success","provider":"https://www.exchangerate-api.com","base_code":"USD",
             "time_last_update_utc":"Tue, 01 Dec 2026 00:02:31 +0000",
             "rates":{"USD":1,"PEN":3.4779,"EUR":0.9118}}""";

    private HttpServer servidor;
    private final AtomicInteger llamadas = new AtomicInteger();
    /** Respuesta de cada llamada en orden; la última se repite. Código 0 = tardar 2 s antes de responder. */
    private List<Respuesta> respuestas = List.of(new Respuesta(200, JSON_OK));

    private record Respuesta(int codigo, String cuerpo) {
    }

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/v6/latest/USD", intercambio -> {
            int n = llamadas.getAndIncrement();
            Respuesta r = respuestas.get(Math.min(n, respuestas.size() - 1));
            int codigo = r.codigo();
            if (codigo == 0) {
                dormir();
                codigo = 200;
            }
            byte[] cuerpo = r.cuerpo().getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(codigo, cuerpo.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(cuerpo);
            }
        });
        servidor.start();
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop(0);
    }

    private static void dormir() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private AppProperties props(String moneda, int timeoutSegundos, int reintentos) {
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v6/latest/USD";
        return new AppProperties(
                new AppProperties.Jwt("una-clave-de-prueba-con-mas-de-32-caracteres", 60),
                new AppProperties.Cors(List.of("http://localhost:4200")),
                new AppProperties.TipoCambio(url, moneda, AppProperties.ClienteHttp.WEBCLIENT, timeoutSegundos, reintentos),
                new AppProperties.Admin("admin", "admin", "admin@x.pe"));
    }

    private TipoCambioCliente restTemplate(AppProperties props) {
        return new RestTemplateTipoCambioCliente(props);
    }

    private TipoCambioCliente webClient(AppProperties props) {
        return new WebClientTipoCambioCliente(WebClient.builder(), props);
    }

    @Test
    void restTemplateLeeLosSolesPorDolar() {
        assertThat(restTemplate(props("PEN", 5, 0)).solesPorDolar()).isEqualByComparingTo("3.4779");
    }

    @Test
    void webClientLeeLosSolesPorDolar() {
        assertThat(webClient(props("PEN", 5, 0)).solesPorDolar()).isEqualByComparingTo("3.4779");
    }

    @Test
    void laMonedaSaleDeLasPropiedades() {
        assertThat(restTemplate(props("EUR", 5, 0)).solesPorDolar()).isEqualByComparingTo("0.9118");
    }

    @Test
    void webClientReintentaSiLaApiFallaUnMomento() {
        respuestas = List.of(new Respuesta(503, "{}"), new Respuesta(200, JSON_OK));

        assertThat(webClient(props("PEN", 5, 2)).solesPorDolar()).isEqualByComparingTo("3.4779");
        assertThat(llamadas.get()).isEqualTo(2);
    }

    @Test
    void webClientSeRindeTrasLosReintentos() {
        respuestas = List.of(new Respuesta(500, "{}"));

        assertThatThrownBy(() -> webClient(props("PEN", 5, 2)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class);
        assertThat(llamadas.get()).isEqualTo(3); // 1 intento + 2 reintentos
    }

    @Test
    void webClientNoReintentaUnError404() {
        respuestas = List.of(new Respuesta(404, "{}"));

        assertThatThrownBy(() -> webClient(props("PEN", 5, 2)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class);
        assertThat(llamadas.get()).isEqualTo(1);
    }

    @Test
    void webClientCortaSiLaApiTardaMasQueElTimeout() {
        respuestas = List.of(new Respuesta(0, JSON_OK));

        assertThatThrownBy(() -> webClient(props("PEN", 1, 0)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class);
    }

    @Test
    void restTemplateConvierteElErrorDeLaApiEnNoDisponible() {
        respuestas = List.of(new Respuesta(500, "{}"));

        assertThatThrownBy(() -> restTemplate(props("PEN", 5, 0)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class);
    }

    @Test
    void monedaQueLaApiNoTraeEsNoDisponible() {
        assertThatThrownBy(() -> restTemplate(props("XYZ", 5, 0)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class)
                .hasMessageContaining("XYZ");
    }

    @Test
    void respuestaSinExitoEsNoDisponible() {
        respuestas = List.of(new Respuesta(200, """
                {"result":"error","error-type":"unsupported-code"}"""));

        assertThatThrownBy(() -> webClient(props("PEN", 5, 0)).solesPorDolar())
                .isInstanceOf(TipoCambioNoDisponibleException.class);
    }
}
