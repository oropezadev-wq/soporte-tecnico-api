package pe.idat.soporte.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import pe.idat.soporte.config.AppProperties;

/**
 * Reglas de acceso de la API.
 * <ul>
 *   <li>Libres: login, Swagger, la consulta del tipo de cambio y las peticiones OPTIONS (preflight de CORS).</li>
 *   <li>Todo lo demás bajo {@code /api/**} exige un token JWT de un usuario con rol ADMIN.</li>
 * </ul>
 * Sin sesiones: cada petición trae su token, por eso CSRF no aplica.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, JwtService jwtService, UserDetailsService usuarios,
                                       @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errores)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults()) // usa el CorsConfigurationSource de CorsConfig
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/tipo-cambio").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // 401 y 403 pasan por GlobalExceptionHandler para tener el mismo formato de error que el resto
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> errores.resolveException(req, res, null, ex))
                        .accessDeniedHandler((req, res, ex) -> errores.resolveException(req, res, null, ex)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarios),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** El administrador sale de app.admin.*; su clave se guarda cifrada con BCrypt, nunca en texto plano. */
    @Bean
    public UserDetailsService usuarios(AppProperties props, PasswordEncoder cifrador) {
        AppProperties.Admin admin = props.admin();
        return new InMemoryUserDetailsManager(User.withUsername(admin.username())
                .password(cifrador.encode(admin.password()))
                .roles("ADMIN")
                .build());
    }

    @Bean
    public PasswordEncoder cifrador() {
        return new BCryptPasswordEncoder();
    }

    /** Compara usuario y clave en el login, usando el UserDetailsService y el PasswordEncoder de arriba. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
