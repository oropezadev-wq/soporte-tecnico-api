package pe.idat.soporte.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.idat.soporte.dto.LoginRequest;
import pe.idat.soporte.dto.LoginResponse;
import pe.idat.soporte.security.JwtService;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión y entrega del token JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    @SecurityRequirements // esta ruta no pide token
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve un token JWT; en Swagger se pega en el botón Authorize")
    @ApiResponse(responseCode = "200", description = "Usuario y clave correctos")
    @ApiResponse(responseCode = "400", description = "Falta el usuario o la clave")
    @ApiResponse(responseCode = "401", description = "Usuario o clave incorrectos")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        // Si la clave no coincide lanza BadCredentialsException, que GlobalExceptionHandler convierte en 401
        Authentication autenticado = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        String token = jwtService.generarToken((UserDetails) autenticado.getPrincipal());
        return new LoginResponse(token, "Bearer", jwtService.minutosDeVigencia());
    }
}
