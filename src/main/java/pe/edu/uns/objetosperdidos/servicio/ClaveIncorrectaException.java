package pe.edu.uns.objetosperdidos.servicio;

/** La contraseña actual ingresada no coincide con la guardada. */
public class ClaveIncorrectaException extends RuntimeException {
    public ClaveIncorrectaException() {
        super("La contraseña actual no es correcta");
    }
}
