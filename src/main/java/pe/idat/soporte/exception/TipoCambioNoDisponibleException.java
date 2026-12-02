package pe.idat.soporte.exception;

/** La API externa de tipo de cambio no respondió a tiempo, falló o no trae la moneda pedida (se responde 503). */
public class TipoCambioNoDisponibleException extends RuntimeException {

    public TipoCambioNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public TipoCambioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
