package pe.edu.uns.objetosperdidos.dominio;

public enum EstadoObjeto {
    DISPONIBLE("Disponible"),
    DEVUELTO("Devuelto");

    private final String etiqueta;

    EstadoObjeto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
