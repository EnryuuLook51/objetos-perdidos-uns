package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.*;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ReporteRepositorio;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Reportes de objetos perdidos y busqueda automatica de coincidencias con los objetos encontrados.
 * Puntaje: misma categoria (50) + palabras en comun en la descripcion (hasta 40) + lugar parecido (10).
 */
@Service
public class ReporteServicio {

    private static final Set<String> PALABRAS_VACIAS = Set.of(
            "con", "sin", "para", "por", "los", "las", "del", "una", "uno", "unos", "unas", "que", "color",
            "dentro", "nombre", "talla", "marca", "mis", "tus", "sus", "muy", "este", "esta");

    private final ReporteRepositorio reportes;
    private final ObjetoRepositorio objetos;

    public ReporteServicio(ReporteRepositorio reportes, ObjetoRepositorio objetos) {
        this.reportes = reportes;
        this.objetos = objetos;
    }

    @Transactional
    public ReportePerdida crear(ReporteForm form) {
        String contacto = form.getContacto() == null || form.getContacto().isBlank() ? null : form.getContacto().trim();
        ReportePerdida r = new ReportePerdida("TMP-" + UUID.randomUUID().toString().substring(0, 12), usuarioActual(),
                form.getDescripcion().trim(), form.getCategoria(), form.getFechaPerdida(),
                form.getLugarAproximado().trim(), contacto);
        reportes.saveAndFlush(r);
        r.asignarCodigo(String.format("REP-%d-%04d", form.getFechaPerdida().getYear(), r.getId()));
        return r;
    }

    @Transactional(readOnly = true)
    public List<ReportePerdida> misReportes() {
        return reportes.findByUsuarioOrderByCreadoEnDesc(usuarioActual());
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional(readOnly = true)
    public List<ReportePerdida> todos() {
        return reportes.findAllByOrderByCreadoEnDesc();
    }

    /** Un reporte solo lo ve su autor o el personal de atencion. */
    @Transactional(readOnly = true)
    public ReportePerdida ver(String codigo) {
        ReportePerdida r = reportes.findByCodigo(codigo).orElseThrow(() -> new ReporteNoEncontradoException(codigo));
        if (!esOperador() && !r.getUsuario().equals(usuarioActual())) {
            throw new AccessDeniedException("El reporte pertenece a otra persona");
        }
        return r;
    }

    /** El autor puede cerrar su reporte; el personal puede marcarlo como recuperado o cerrarlo. */
    @Transactional
    public ReportePerdida cambiarEstado(String codigo, EstadoReporte nuevo) {
        ReportePerdida r = ver(codigo);
        if (nuevo == EstadoReporte.RESUELTO && !esOperador()) {
            throw new AccessDeniedException("Solo el personal de atención marca un reporte como recuperado");
        }
        r.cambiarEstado(nuevo);
        return r;
    }

    @Transactional(readOnly = true)
    public List<Coincidencia> coincidencias(ReportePerdida r) {
        if (!r.estaAbierto()) {
            return List.of();
        }
        Set<String> palabras = palabras(r.getDescripcion());
        Set<String> lugar = palabras(r.getLugarAproximado());
        return objetos.buscar(EstadoObjeto.DISPONIBLE, r.getCategoria(), null, null).stream()
                .filter(o -> !o.getFechaHallazgo().isBefore(r.getFechaPerdida().minusDays(1)))
                .map(o -> new Coincidencia(o, puntaje(palabras, lugar, o)))
                .sorted(Comparator.comparingInt(Coincidencia::puntaje).reversed()
                        .thenComparing(c -> c.objeto().getFechaHallazgo()))
                .limit(5)
                .toList();
    }

    /** Cantidad de coincidencias por reporte (para las listas). */
    @Transactional(readOnly = true)
    public Map<String, Integer> conteoCoincidencias(List<ReportePerdida> lista) {
        Map<String, Integer> conteo = new HashMap<>();
        lista.forEach(r -> conteo.put(r.getCodigo(), coincidencias(r).size()));
        return conteo;
    }

    @Transactional(readOnly = true)
    public long abiertos() {
        return reportes.countByEstado(EstadoReporte.ABIERTO);
    }

    private static int puntaje(Set<String> palabras, Set<String> lugar, ObjetoEncontrado o) {
        Set<String> delObjeto = palabras(o.getDescripcion());
        long comunes = palabras.stream().filter(delObjeto::contains).count();
        int porTexto = palabras.isEmpty() ? 0 : (int) Math.round(40.0 * Math.min(1.0, comunes / (double) Math.min(3, palabras.size())));
        boolean mismoLugar = palabras(o.getLugarHallazgo()).stream().anyMatch(lugar::contains);
        return 50 + porTexto + (mismoLugar ? 10 : 0);
    }

    static Set<String> palabras(String texto) {
        String sinTildes = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return Arrays.stream(sinTildes.split("[^a-z0-9]+"))
                .filter(p -> p.length() >= 3 && !PALABRAS_VACIAS.contains(p))
                .collect(Collectors.toSet());
    }

    private static String usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "sistema";
    }

    private static boolean esOperador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
    }
}
