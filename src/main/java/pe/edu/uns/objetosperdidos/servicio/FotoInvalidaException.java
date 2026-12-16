package pe.edu.uns.objetosperdidos.servicio;

public class FotoInvalidaException extends RuntimeException {
    public FotoInvalidaException(String mensaje) {
        super(mensaje);
    }
}
