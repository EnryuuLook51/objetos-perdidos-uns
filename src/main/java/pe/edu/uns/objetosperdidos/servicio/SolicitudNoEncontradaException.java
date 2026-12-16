package pe.edu.uns.objetosperdidos.servicio;

public class SolicitudNoEncontradaException extends RuntimeException {
    public SolicitudNoEncontradaException(String codigo) {
        super("No existe la solicitud " + codigo);
    }
}
