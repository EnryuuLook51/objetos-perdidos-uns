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

    /** Ruta de la ilustracion de la categoria dentro de /static. */
    /** Version pequena de la ilustracion, para iconos de listas. */
    public String getMini() {
        return getImagen().replace("/img/", "/img/mini/");
    }

    public String getImagen() {
        return "/img/cat-" + name().toLowerCase().replace('_', '-') + ".png";
    }
}
