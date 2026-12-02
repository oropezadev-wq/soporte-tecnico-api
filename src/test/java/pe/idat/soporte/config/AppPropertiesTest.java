package pe.idat.soporte.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** application.properties llega completo al record AppProperties y los valores inválidos impiden arrancar. */
@SpringBootTest
@ActiveProfiles("test")
class AppPropertiesTest {

    @Autowired
    private AppProperties props;

    @Test
    void leeLasPropiedadesConPrefijoApp() {
        assertThat(props.jwt().expirationMinutes()).isEqualTo(60);
        assertThat(props.jwt().secret()).hasSizeGreaterThanOrEqualTo(32);
        assertThat(props.cors().allowedOrigins()).containsExactly("http://localhost:4200", "http://localhost:3000");
        assertThat(props.tipoCambio().moneda()).isEqualTo("PEN");
        assertThat(props.tipoCambio().cliente()).isEqualTo(AppProperties.ClienteHttp.RESTTEMPLATE);
        assertThat(props.admin().username()).isEqualTo("admin");
    }

    @Configuration
    @EnableConfigurationProperties(AppProperties.class)
    static class SoloPropiedades {
    }

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(SoloPropiedades.class)
            .withPropertyValues(
                    "app.jwt.expiration-minutes=30",
                    "app.cors.allowed-origins=http://localhost:4200",
                    "app.tipo-cambio.url=http://localhost/tasas",
                    "app.tipo-cambio.moneda=PEN",
                    "app.tipo-cambio.cliente=webclient",
                    "app.tipo-cambio.timeout-segundos=3",
                    "app.tipo-cambio.reintentos=1",
                    "app.admin.username=admin",
                    "app.admin.password=clave",
                    "app.admin.email=admin@x.pe");

    @Test
    void elClienteSeEligePorPropiedad() {
        contexto.withPropertyValues("app.jwt.secret=una-clave-de-prueba-con-mas-de-32-caracteres")
                .run(ctx -> assertThat(ctx.getBean(AppProperties.class).tipoCambio().cliente())
                        .isEqualTo(AppProperties.ClienteHttp.WEBCLIENT));
    }

    @Test
    void unaClaveJwtCortaImpideArrancar() {
        contexto.withPropertyValues("app.jwt.secret=corta")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("jwt.secret"));
    }
}
