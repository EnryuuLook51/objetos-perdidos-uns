package pe.edu.uns.objetosperdidos.servicio;

import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;

import java.time.LocalDate;
import java.util.List;

/** Indicadores y series del panel principal. */
public record Estadisticas(
        long total,
        long disponibles,
        long devueltos,
        long destinoFinal,
        long sinReclamar,
        int tasaDevolucion,
        Double diasPromedioDevolucion,
        long hallados7Dias,
        List<Conteo<Categoria>> porCategoria,
        List<Conteo<String>> porLugar,
        List<TasaLugar> tasaPorLugar,
        List<Semana> semanas,
        List<List<Dia>> calendario,
        int maximoDia,
        List<ObjetoEncontrado> recientes,
        List<Devolucion> ultimasDevoluciones) {

    /** Un valor con su cantidad y el porcentaje respecto del maximo (para dibujar barras). */
    public record Conteo<T>(T valor, long cantidad, int porcentaje) {
    }

    /** Objetos hallados y devueltos en una semana (lunes a domingo). */
    public record Semana(LocalDate inicio, long hallados, long devueltos) {
    }

    /** Hallazgos de un dia, con su nivel 0 a 4 para el mapa de calor. */
    public record Dia(LocalDate fecha, long cantidad, int nivel, boolean futuro) {
    }

    /** Porcentaje de objetos devueltos de un lugar. */
    public record TasaLugar(String lugar, long total, long devueltos, int tasa) {
    }

    /** Partes del total para la barra segmentada (disponibles recientes, sin reclamar y devueltos). */
    public int porcentajeDe(long parte) {
        return total == 0 ? 0 : (int) Math.round(parte * 100.0 / total);
    }
}
