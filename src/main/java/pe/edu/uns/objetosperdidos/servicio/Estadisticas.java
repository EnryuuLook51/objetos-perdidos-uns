package pe.edu.uns.objetosperdidos.servicio;

import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;

import java.util.List;

/** Indicadores del panel principal. */
public record Estadisticas(
        long total,
        long disponibles,
        long devueltos,
        int tasaDevolucion,
        Double diasPromedioDevolucion,
        long hallados7Dias,
        List<Conteo<Categoria>> porCategoria,
        List<Conteo<String>> porLugar,
        List<ObjetoEncontrado> recientes,
        List<Devolucion> ultimasDevoluciones) {

    /** Un valor con su cantidad y el porcentaje respecto del maximo (para dibujar barras). */
    public record Conteo<T>(T valor, long cantidad, int porcentaje) {
    }
}
