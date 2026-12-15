package pe.edu.uns.objetosperdidos.servicio;

public class ObjetoNoEncontradoException extends RuntimeException {
    public ObjetoNoEncontradoException(String codigo) {
        super("No existe un objeto con código " + codigo + ".");
    }
}
