package pe.idat.soporte.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.idat.soporte.client.TipoCambioCliente;
import pe.idat.soporte.exception.TipoCambioNoDisponibleException;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tipo de cambio y costo en dólares por HTTP. La API externa se reemplaza por un doble que
 * responde 3.50 soles por dólar, así el resultado es fijo y la prueba no necesita internet.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TipoCambioControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TipoCambioCliente tipoCambio;

    @BeforeEach
    void tipoCambioFijo() {
        when(tipoCambio.solesPorDolar()).thenReturn(new BigDecimal("3.50"));
        when(tipoCambio.nombre()).thenReturn("RestTemplate");
    }

    private long crear(String ruta, String json) throws Exception {
        String cuerpo = mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    private long solicitudConCosto(String email, String costo) throws Exception {
        long clienteId = crear("/api/v1/clientes", """
                {"nombre":"Cliente dólares","email":"%s","telefono":"987654321"}""".formatted(email));
        return crear("/api/v1/solicitudes", """
                {"titulo":"Cambio de disco","descripcion":"Disco dañado","prioridad":"MEDIA","costo":%s,"clienteId":%d}"""
                .formatted(costo, clienteId));
    }

    @Test
    void elTipoCambioSeConsultaSinToken() throws Exception {
        mvc.perform(get("/api/v1/tipo-cambio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monedaBase").value("USD"))
                .andExpect(jsonPath("$.moneda").value("PEN"))
                .andExpect(jsonPath("$.valor").value(3.50))
                .andExpect(jsonPath("$.cliente").value("RestTemplate"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void costoEnDolaresDivideEntreElTipoDeCambio() throws Exception {
        long id = solicitudConCosto("dolares@x.pe", "350.00");

        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitudId").value(id))
                .andExpect(jsonPath("$.costoSoles").value(350.00))
                .andExpect(jsonPath("$.tipoCambio").value(3.50))
                .andExpect(jsonPath("$.costoDolares").value(100.00));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void costoEnDolaresRedondeaADosDecimales() throws Exception {
        long id = solicitudConCosto("redondeo@x.pe", "120.50");

        // 120.50 / 3.50 = 34.428... → 34.43
        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costoDolares").value(34.43));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void solicitudSinCostoDevuelve409() throws Exception {
        long clienteId = crear("/api/v1/clientes", """
                {"nombre":"Sin costo","email":"sincosto@x.pe","telefono":"987654321"}""");
        long id = crear("/api/v1/solicitudes", """
                {"titulo":"Revisar impresora","descripcion":"No imprime","prioridad":"BAJA","clienteId":%d}"""
                .formatted(clienteId));

        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", id))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void solicitudInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void apiExternaCaidaDevuelve503() throws Exception {
        long id = solicitudConCosto("caida@x.pe", "50.00");
        when(tipoCambio.solesPorDolar()).thenThrow(new TipoCambioNoDisponibleException("No se pudo consultar el tipo de cambio"));

        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", id))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.estado").value(503));
    }

    @Test
    void costoEnDolaresSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/v1/solicitudes/{id}/costo-dolares", 1))
                .andExpect(status().isUnauthorized());
    }
}
