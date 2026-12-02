package pe.idat.soporte.security;

import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pe.idat.soporte.config.AppProperties;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login, token JWT y rutas libres o protegidas, probados por HTTP con la configuración real. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppProperties props;

    private String login(String usuario, String clave) {
        return """
                {"username":"%s","password":"%s"}""".formatted(usuario, clave);
    }

    private String tokenValido() throws Exception {
        String cuerpo = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(props.admin().username(), props.admin().password())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    @Test
    void loginCorrectoDevuelveTokenBearer() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(props.admin().username(), props.admin().password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnMinutos").value(60))
                .andExpect(jsonPath("$.token").isString());
    }

    @Test
    void conTokenSeAccedeALaApi() throws Exception {
        mvc.perform(get("/api/v1/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenValido()))
                .andExpect(status().isOk());
    }

    @Test
    void claveIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(props.admin().username(), "otra-clave")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o clave incorrectos"));
    }

    @Test
    void loginSinUsuarioDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("", "admin")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.username").exists());
    }

    @Test
    void sinTokenDevuelve401ConElFormatoDeError() throws Exception {
        mvc.perform(get("/api/v1/solicitudes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.ruta").value("/api/v1/solicitudes"))
                .andExpect(jsonPath("$.mensaje", containsString("/api/v1/auth/login")));
    }

    @Test
    void tokenAlteradoDevuelve401() throws Exception {
        String token = tokenValido();
        String alterado = token.substring(0, token.length() - 3) + "abc";
        mvc.perform(get("/api/v1/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + alterado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFirmadoConOtraClaveDevuelve401() throws Exception {
        String falso = Jwts.builder().subject("admin")
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor("otra-clave-que-no-es-la-de-la-api-123456".getBytes(StandardCharsets.UTF_8)))
                .compact();
        mvc.perform(get("/api/v1/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + falso))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenVencidoDevuelve401() throws Exception {
        String vencido = Jwts.builder().subject("admin")
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(props.jwt().secret().getBytes(StandardCharsets.UTF_8)))
                .compact();
        mvc.perform(get("/api/v1/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerEsPublicoYDeclaraElToken() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearer-jwt.scheme").value("bearer"));
    }
}
