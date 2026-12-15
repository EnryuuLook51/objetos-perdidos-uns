package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;

/** Calcula los indicadores del panel a partir de los objetos y devoluciones registrados. */
@Service
public class PanelServicio {

    private final ObjetoRepositorio objetos;
    private final DevolucionRepositorio devoluciones;

    public PanelServicio(ObjetoRepositorio objetos, DevolucionRepositorio devoluciones) {
        this.objetos = objetos;
        this.devoluciones = devoluciones;
    }

    @Transactional(readOnly = true)
    public Estadisticas calcular() {
        long disponibles = objetos.countByEstado(EstadoObjeto.DISPONIBLE);
        long devueltos = objetos.countByEstado(EstadoObjeto.DEVUELTO);
        long total = disponibles + devueltos;
        int tasa = total == 0 ? 0 : (int) Math.round(devueltos * 100.0 / total);

        List<Devolucion> todas = devoluciones.findAllByOrderByRegistradoEnDesc();
        Double dias = todas.isEmpty() ? null : todas.stream()
                .mapToLong(d -> ChronoUnit.DAYS.between(d.getObjeto().getFechaHallazgo(), d.getFechaEntrega()))
                .average().orElse(0);

        LocalDate haceSieteDias = LocalDate.now().minusDays(7);
        long ultimos7 = objetos.findAll().stream().filter(o -> o.getFechaHallazgo().isAfter(haceSieteDias)).count();

        return new Estadisticas(total, disponibles, devueltos, tasa, dias, ultimos7,
                conteos(objetos.contarPorCategoria(), v -> (Categoria) v, 6),
                conteos(objetos.contarPorLugar(), v -> (String) v, 5),
                objetos.findTop5ByOrderByRegistradoEnDesc(),
                todas.stream().limit(5).toList());
    }

    private static <T> List<Estadisticas.Conteo<T>> conteos(List<Object[]> filas, Function<Object, T> tipo, int limite) {
        long maximo = filas.stream().mapToLong(f -> (Long) f[1]).max().orElse(1);
        return filas.stream().limit(limite)
                .map(f -> new Estadisticas.Conteo<>(tipo.apply(f[0]), (Long) f[1],
                        (int) Math.max(4, Math.round((Long) f[1] * 100.0 / maximo))))
                .toList();
    }
}
