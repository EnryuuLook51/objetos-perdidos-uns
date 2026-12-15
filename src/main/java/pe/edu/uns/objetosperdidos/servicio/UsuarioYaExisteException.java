package pe.edu.uns.objetosperdidos.servicio;

public class UsuarioYaExisteException extends RuntimeException {
    public UsuarioYaExisteException(String nombreUsuario) {
        super("El nombre de usuario " + nombreUsuario + " ya está registrado.");
    }
}
