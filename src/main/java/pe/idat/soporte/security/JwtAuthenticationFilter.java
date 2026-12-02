package pe.idat.soporte.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lee el encabezado {@code Authorization: Bearer <token>} de cada petición.
 * Si el token es válido, deja al usuario autenticado para esa petición; si no hay token o no es
 * válido, la petición sigue sin usuario y Spring Security responde 401 en las rutas protegidas.
 * No es un @Component: si lo fuera, Spring Boot también lo registraría como filtro del servidor
 * y correría fuera de Spring Security. Se crea en {@link SecurityConfig}.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService usuarios;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado != null && encabezado.startsWith(PREFIJO)) {
            autenticar(encabezado.substring(PREFIJO.length()), request);
        }
        chain.doFilter(request, response);
    }

    private void autenticar(String token, HttpServletRequest request) {
        try {
            UserDetails usuario = usuarios.loadUserByUsername(jwtService.obtenerUsuario(token));
            var autenticacion = UsernamePasswordAuthenticationToken.authenticated(
                    usuario, null, usuario.getAuthorities());
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            // Token alterado, vencido o de un usuario que ya no existe: se trata como si no hubiera token
            SecurityContextHolder.clearContext();
        }
    }

    /** Swagger y el login no necesitan token. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath();
        return ruta.startsWith("/api/v1/auth/") || ruta.startsWith("/swagger-ui") || ruta.startsWith("/v3/api-docs");
    }
}
