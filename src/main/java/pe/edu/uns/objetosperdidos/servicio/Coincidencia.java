package pe.edu.uns.objetosperdidos.servicio;

import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;

/** Objeto encontrado que podria corresponder a un reporte de perdida, con su puntaje (0 a 100). */
public record Coincidencia(ObjetoEncontrado objeto, int puntaje) {

    public String getNivel() {
        return puntaje >= 75 ? "Alta" : puntaje >= 55 ? "Media" : "Baja";
    }
}
