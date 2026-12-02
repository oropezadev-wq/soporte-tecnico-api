package pe.idat.soporte.service.impl;

import org.springframework.stereotype.Service;
import pe.idat.soporte.client.TipoCambioCliente;
import pe.idat.soporte.config.AppProperties;
import pe.idat.soporte.dto.CostoDolaresResponse;
import pe.idat.soporte.dto.TipoCambioResponse;
import pe.idat.soporte.exception.RecursoNoEncontradoException;
import pe.idat.soporte.exception.ReglaNegocioException;
import pe.idat.soporte.model.Solicitud;
import pe.idat.soporte.repository.SolicitudRepositorio;
import pe.idat.soporte.service.TipoCambioService;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Sin @Transactional a propósito: la llamada a la API externa puede tardar segundos y no debe
 * tener ocupada una conexión a la base mientras espera. Solo se lee la solicitud.
 */
@Service
public class TipoCambioServiceImpl implements TipoCambioService {

    private final TipoCambioCliente cliente;
    private final SolicitudRepositorio solicitudes;
    private final String moneda;

    public TipoCambioServiceImpl(TipoCambioCliente cliente, SolicitudRepositorio solicitudes, AppProperties props) {
        this.cliente = cliente;
        this.solicitudes = solicitudes;
        this.moneda = props.tipoCambio().moneda();
    }

    @Override
    public TipoCambioResponse consultar() {
        return new TipoCambioResponse("USD", moneda, cliente.solesPorDolar(), cliente.nombre());
    }

    @Override
    public CostoDolaresResponse costoEnDolares(Long solicitudId) {
        Solicitud solicitud = solicitudes.findById(solicitudId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud", solicitudId));
        BigDecimal costoSoles = solicitud.getCosto();
        if (costoSoles == null) {
            throw new ReglaNegocioException("La solicitud " + solicitudId + " no tiene costo registrado");
        }
        BigDecimal tipoCambio = cliente.solesPorDolar();
        BigDecimal costoDolares = costoSoles.divide(tipoCambio, 2, RoundingMode.HALF_UP);
        return new CostoDolaresResponse(solicitudId, costoSoles, tipoCambio, costoDolares, cliente.nombre());
    }
}
