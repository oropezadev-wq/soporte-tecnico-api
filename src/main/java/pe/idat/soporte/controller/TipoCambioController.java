package pe.idat.soporte.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.idat.soporte.dto.TipoCambioResponse;
import pe.idat.soporte.service.TipoCambioService;

@RestController
@RequestMapping("/api/v1/tipo-cambio")
@Tag(name = "Tipo de cambio", description = "Dólar a soles, consultado en una API externa")
public class TipoCambioController {

    private final TipoCambioService tipoCambioService;

    public TipoCambioController(TipoCambioService tipoCambioService) {
        this.tipoCambioService = tipoCambioService;
    }

    @GetMapping
    @SecurityRequirements // consulta pública: no pide token
    @Operation(summary = "Consultar el tipo de cambio del día",
            description = "Indica también qué cliente HTTP lo consultó (RestTemplate o WebClient)")
    @ApiResponse(responseCode = "200", description = "Tipo de cambio obtenido")
    @ApiResponse(responseCode = "503", description = "La API externa no respondió")
    public TipoCambioResponse consultar() {
        return tipoCambioService.consultar();
    }
}
