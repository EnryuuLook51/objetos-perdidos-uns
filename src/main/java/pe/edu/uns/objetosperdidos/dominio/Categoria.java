package pe.edu.uns.objetosperdidos.dominio;

public enum Categoria {
    ELECTRONICO("Electrónico"),
    DOCUMENTO("Documento"),
    ROPA("Ropa y accesorios"),
    UTIL_ESCOLAR("Útil escolar"),
    LLAVES("Llaves"),
    OTRO("Otro");

    private final String etiqueta;

    Categoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
