package pe.idat.soporte.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Datos generales que muestra Swagger UI en /swagger-ui.html.
 * Declara el esquema "bearer" para que aparezca el botón Authorize, donde se pega el token del login.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearer-jwt";

    @Bean
    public OpenAPI documentacion() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA))
                .info(new Info()
                .title("API de Solicitudes de Soporte Técnico")
                .version("1.0.0")
                .description("Registra, consulta, actualiza y elimina solicitudes de soporte técnico, "
                        + "sus clientes y los técnicos que las atienden. Los datos se guardan en PostgreSQL. "
                        + "Para usarla: POST /api/v1/auth/login, copiar el token y pegarlo en Authorize.")
                .contact(new Contact()
                        .name("Equipo Soporte Técnico - IDAT")
                        .email("oropeza.dev@gmail.com")
                        .url("https://github.com/oropezadev-wq/soporte-tecnico-api"))
                .license(new License()
                        .name("MIT")
                        .url("https://opensource.org/licenses/MIT")));
    }
}
