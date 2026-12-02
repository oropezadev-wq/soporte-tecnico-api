package pe.idat.soporte.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import pe.idat.soporte.config.AppProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Crea y valida los JSON Web Tokens.
 * El token lleva el usuario (subject), sus roles y la fecha de vencimiento, firmado con HMAC-SHA
 * usando {@code app.jwt.secret} (HS256, HS384 o HS512 según el largo de la clave): si alguien
 * cambia el contenido, la firma deja de coincidir.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final Duration duracion;

    public JwtService(AppProperties props) {
        this.clave = Keys.hmacShaKeyFor(props.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.duracion = Duration.ofMinutes(props.jwt().expirationMinutes());
    }

    public String generarToken(UserDetails usuario) {
        Instant ahora = Instant.now();
        List<String> roles = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("roles", roles)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }

    /**
     * Devuelve el usuario del token.
     *
     * @throws JwtException si la firma no coincide, el token está vencido o mal formado
     */
    public String obtenerUsuario(String token) {
        Claims datos = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        return datos.getSubject();
    }

    public long minutosDeVigencia() {
        return duracion.toMinutes();
    }
}
