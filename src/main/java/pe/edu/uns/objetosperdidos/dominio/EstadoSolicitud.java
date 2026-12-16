package pe.edu.uns.objetosperdidos.dominio;

/** Estados de una solicitud "Es mio" sobre un objeto encontrado. */
public enum EstadoSolicitud {
    PENDIENTE("En revisión"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada"),
    ENTREGADA("Entregada");

    private final String etiqueta;

    EstadoSolicitud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean estaActiva() {
        return this == PENDIENTE || this == APROBADA;
    }
}
