package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Calcula los indicadores y las series del panel a partir de los objetos y devoluciones registrados. */
@Service
public class PanelServicio {

    static final int SEMANAS = 8;
    static final int SEMANAS_CALENDARIO = 6;

    private final ObjetoRepositorio objetos;
    private final DevolucionRepositorio devoluciones;
    private final int diasAlerta;

    public PanelServicio(ObjetoRepositorio objetos, DevolucionRepositorio devoluciones,
                         @Value("${app.custodia.dias-alerta:21}") int diasAlerta) {
        this.objetos = objetos;
        this.devoluciones = devoluciones;
        this.diasAlerta = diasAlerta;
    }

    @Transactional(readOnly = true)
    public Estadisticas calcular() {
        LocalDate hoy = LocalDate.now();
        List<ObjetoEncontrado> todos = objetos.findAll();
        List<Devolucion> todas = devoluciones.findAllByOrderByRegistradoEnDesc();

        long disponibles = todos.stream().filter(ObjetoEncontrado::estaDisponible).count();
        long devueltos = todos.stream().filter(o -> o.getEstado() == EstadoObjeto.DEVUELTO).count();
        long destinoFinal = todos.stream().filter(o -> o.getEstado().esDestinoFinal()).count();
        long sinReclamar = todos.stream().filter(o -> o.estaDisponible() && o.getDiasEnCustodia() >= diasAlerta).count();
        int tasa = todos.isEmpty() ? 0 : (int) Math.round(devueltos * 100.0 / todos.size());
        Double dias = todas.isEmpty() ? null : todas.stream()
                .mapToLong(d -> ChronoUnit.DAYS.between(d.getObjeto().getFechaHallazgo(), d.getFechaEntrega()))
                .average().orElse(0);
        long ultimos7 = todos.stream().filter(o -> o.getFechaHallazgo().isAfter(hoy.minusDays(7))).count();

        return new Estadisticas(todos.size(), disponibles, devueltos, destinoFinal, sinReclamar, tasa, dias, ultimos7,
                conteos(objetos.contarPorCategoria(), v -> (Categoria) v, 6),
                conteos(objetos.contarPorLugar(), v -> (String) v, 5),
                tasaPorLugar(todos),
                semanas(todos, todas, hoy),
                calendario(todos, hoy),
                (int) maximoDiario(todos, hoy),
                objetos.findTop5ByOrderByRegistradoEnDesc(),
                todas.stream().limit(5).toList());
    }

    /** Ultimas semanas, de la mas antigua a la actual: hallados por fecha de hallazgo y devueltos por fecha de entrega. */
    static List<Estadisticas.Semana> semanas(List<ObjetoEncontrado> todos, List<Devolucion> todas, LocalDate hoy) {
        LocalDate lunesActual = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Estadisticas.Semana> lista = new ArrayList<>();
        for (int i = SEMANAS - 1; i >= 0; i--) {
            LocalDate inicio = lunesActual.minusWeeks(i);
            LocalDate fin = inicio.plusDays(7);
            long h = todos.stream().filter(o -> enRango(o.getFechaHallazgo(), inicio, fin)).count();
            long d = todas.stream().filter(x -> enRango(x.getFechaEntrega(), inicio, fin)).count();
            lista.add(new Estadisticas.Semana(inicio, h, d));
        }
        return lista;
    }

    /** Mapa de calor de hallazgos: columnas = semanas, filas = dias de lunes a domingo. */
    static List<List<Estadisticas.Dia>> calendario(List<ObjetoEncontrado> todos, LocalDate hoy) {
        Map<LocalDate, Long> porDia = todos.stream()
                .collect(Collectors.groupingBy(ObjetoEncontrado::getFechaHallazgo, Collectors.counting()));
        long maximo = Math.max(3, maximoDiario(todos, hoy));
        LocalDate inicio = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(SEMANAS_CALENDARIO - 1);
        List<List<Estadisticas.Dia>> semanas = new ArrayList<>();
        for (int s = 0; s < SEMANAS_CALENDARIO; s++) {
            List<Estadisticas.Dia> dias = new ArrayList<>();
            for (int d = 0; d < 7; d++) {
                LocalDate f = inicio.plusDays(s * 7L + d);
                long c = porDia.getOrDefault(f, 0L);
                int nivel = c == 0 ? 0 : (int) Math.max(1, Math.ceil(c * 4.0 / maximo));
                dias.add(new Estadisticas.Dia(f, c, nivel, f.isAfter(hoy)));
            }
            semanas.add(dias);
        }
        return semanas;
    }

    private static long maximoDiario(List<ObjetoEncontrado> todos, LocalDate hoy) {
        LocalDate desde = hoy.minusWeeks(SEMANAS_CALENDARIO);
        return todos.stream().filter(o -> o.getFechaHallazgo().isAfter(desde))
                .collect(Collectors.groupingBy(ObjetoEncontrado::getFechaHallazgo, Collectors.counting()))
                .values().stream().mapToLong(Long::longValue).max().orElse(0);
    }

    private static List<Estadisticas.TasaLugar> tasaPorLugar(List<ObjetoEncontrado> todos) {
        return todos.stream().collect(Collectors.groupingBy(ObjetoEncontrado::getLugarHallazgo)).entrySet().stream()
                .map(e -> {
                    long total = e.getValue().size();
                    long dev = e.getValue().stream().filter(o -> !o.estaDisponible()).count();
                    return new Estadisticas.TasaLugar(e.getKey(), total, dev, (int) Math.round(dev * 100.0 / total));
                })
                .sorted(Comparator.comparingLong(Estadisticas.TasaLugar::total).reversed()
                        .thenComparing(Estadisticas.TasaLugar::lugar))
                .limit(6)
                .toList();
    }

    private static boolean enRango(LocalDate f, LocalDate desde, LocalDate hastaExclusivo) {
        return !f.isBefore(desde) && f.isBefore(hastaExclusivo);
    }

    private static <T> List<Estadisticas.Conteo<T>> conteos(List<Object[]> filas, Function<Object, T> tipo, int limite) {
        long maximo = filas.stream().mapToLong(f -> (Long) f[1]).max().orElse(1);
        return filas.stream().limit(limite)
                .map(f -> new Estadisticas.Conteo<>(tipo.apply(f[0]), (Long) f[1],
                        (int) Math.max(4, Math.round((Long) f[1] * 100.0 / maximo))))
                .toList();
    }
}
