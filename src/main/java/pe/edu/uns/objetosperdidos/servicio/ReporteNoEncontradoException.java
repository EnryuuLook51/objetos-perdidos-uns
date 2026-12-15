package pe.edu.uns.objetosperdidos.servicio;

public class ReporteNoEncontradoException extends RuntimeException {
    public ReporteNoEncontradoException(String codigo) {
        super("No existe el reporte " + codigo + ".");
    }
}
