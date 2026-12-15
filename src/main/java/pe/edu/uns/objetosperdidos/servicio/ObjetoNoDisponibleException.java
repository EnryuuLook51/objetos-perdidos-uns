package pe.edu.uns.objetosperdidos.servicio;

/** Se lanza cuando se intenta devolver un objeto que ya fue devuelto. */
public class ObjetoNoDisponibleException extends RuntimeException {
    public ObjetoNoDisponibleException(String codigo) {
        super("El objeto " + codigo + " ya fue devuelto y no admite otra devolución.");
    }
}
