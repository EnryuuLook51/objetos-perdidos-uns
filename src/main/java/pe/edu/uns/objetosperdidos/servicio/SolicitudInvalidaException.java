package pe.edu.uns.objetosperdidos.servicio;

/** La solicitud no se puede crear o resolver en su estado actual. */
public class SolicitudInvalidaException extends RuntimeException {
    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
