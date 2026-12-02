package pe.idat.soporte.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * CORS: qué páginas web (orígenes) pueden llamar a la API desde el navegador.
 * Los orígenes salen de {@code app.cors.allowed-origins}; para agregar uno basta con editar
 * application.properties. Un origen que no está en la lista recibe 403 en el preflight.
 */
@Configuration
public class CorsConfig {

    /** El navegador puede guardar la respuesta del preflight (OPTIONS) durante una hora. */
    private static final long SEGUNDOS_PREFLIGHT = 3600;

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(props.cors().allowedOrigins());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cfg.setExposedHeaders(List.of("Location"));
        cfg.setMaxAge(SEGUNDOS_PREFLIGHT);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", cfg);
        return fuente;
    }
}
