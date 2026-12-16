package pe.edu.uns.objetosperdidos.dominio;

public enum EstadoObjeto {
    DISPONIBLE("Disponible"),
    DEVUELTO("Devuelto"),
    /** Destino final de un objeto no reclamado tras el plazo de custodia. */
    DONADO("Donado"),
    DESECHADO("Desechado");

    private final String etiqueta;

    EstadoObjeto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esDestinoFinal() {
        return this == DONADO || this == DESECHADO;
    }
}
