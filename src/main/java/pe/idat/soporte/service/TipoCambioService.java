package pe.idat.soporte.service;

import pe.idat.soporte.dto.CostoDolaresResponse;
import pe.idat.soporte.dto.TipoCambioResponse;

/** Casos de uso que dependen del tipo de cambio consultado en la API externa. */
public interface TipoCambioService {

    TipoCambioResponse consultar();

    /** Convierte a dólares el costo (en soles) de una solicitud. */
    CostoDolaresResponse costoEnDolares(Long solicitudId);
}
