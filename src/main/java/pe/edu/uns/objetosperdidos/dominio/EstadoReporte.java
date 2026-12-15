package pe.edu.uns.objetosperdidos.dominio;

public enum EstadoReporte {
    ABIERTO("Buscando"),
    RESUELTO("Recuperado"),
    CERRADO("Cerrado");

    private final String etiqueta;

    EstadoReporte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
