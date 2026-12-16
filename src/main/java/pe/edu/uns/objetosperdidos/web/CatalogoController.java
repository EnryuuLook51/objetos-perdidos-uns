package pe.edu.uns.objetosperdidos.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;

import pe.edu.uns.objetosperdidos.servicio.Estadisticas;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Comparator;
import java.util.List;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.servicio.ObjetoNoEncontradoException;
import pe.edu.uns.objetosperdidos.servicio.PanelServicio;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;

@Controller
public class CatalogoController {

    private final ObjetoServicio servicio;
    private final PanelServicio panel;
    private final ReporteServicio reportes;
    private final pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes;
    private final int diasAlerta;

    public CatalogoController(ObjetoServicio servicio, PanelServicio panel, ReporteServicio reportes,
                              pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes,
                              @Value("${app.custodia.dias-alerta:21}") int diasAlerta) {
        this.servicio = servicio;
        this.panel = panel;
        this.reportes = reportes;
        this.diasAlerta = diasAlerta;
        this.solicitudes = solicitudes;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/panel";
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        Estadisticas e = panel.calcular();
        model.addAttribute("e", e);
        model.addAttribute("semanasJson", semanasJson(e));
        model.addAttribute("diasAlerta", diasAlerta);
        List<ObjetoEncontrado> custodiaLarga = servicio.catalogo(null, null).stream()
                .filter(o -> o.getDiasEnCustodia() >= diasAlerta)
                .sorted(Comparator.comparing(ObjetoEncontrado::getFechaHallazgo)).toList();
        // En el panel solo se muestran los 6 mas antiguos; el resto se ve en el catalogo
        model.addAttribute("enCustodiaLarga", custodiaLarga.stream().limit(6).toList());
        model.addAttribute("totalCustodiaLarga", custodiaLarga.size());
        var mios = reportes.misReportes().stream().filter(r -> r.estaAbierto()).toList();
        model.addAttribute("misReportes", mios);
        model.addAttribute("misAprobadas", esOperador() ? List.of() : solicitudes.mias().stream()
                .filter(sol -> sol.getEstado() == pe.edu.uns.objetosperdidos.dominio.EstadoSolicitud.APROBADA).toList());
        model.addAttribute("coincidenciasMias", reportes.conteoCoincidencias(mios).values().stream().mapToInt(Integer::intValue).sum());
        return "panel";
    }

    /** Serie semanal para el grafico de lineas (se lee con JSON.parse en panel.js). */
    private static String semanasJson(Estadisticas e) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("d MMM", new Locale("es", "PE"));
        StringBuilder sb = new StringBuilder("[");
        for (Estadisticas.Semana s : e.semanas()) {
            if (sb.length() > 1) sb.append(',');
            sb.append(String.format("{\"semana\":\"%s\",\"hallados\":%d,\"devueltos\":%d}",
                    s.inicio().format(f).replace(".", ""), s.hallados(), s.devueltos()));
        }
        return sb.append(']').toString();
    }

    @GetMapping("/objetos/{codigo}")
    public String ficha(@PathVariable String codigo, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("objeto", servicio.buscarPorCodigo(codigo));
        } catch (ObjetoNoEncontradoException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/catalogo";
        }
        model.addAttribute("devolucion", servicio.devolucionDe(codigo).orElse(null));
        model.addAttribute("diasAlerta", diasAlerta);
        ObjetoEncontrado actual = (ObjetoEncontrado) model.getAttribute("objeto");
        model.addAttribute("parecidos", servicio.catalogo(actual.getCategoria(), null).stream()
                .filter(o -> !o.getCodigo().equals(codigo)).limit(4).toList());
        model.addAttribute("diasDestino", servicio.getDiasDestino());
        if (esOperador()) {
            model.addAttribute("solicitudes", solicitudes.delObjeto(actual));
            model.addAttribute("destinoForm", new pe.edu.uns.objetosperdidos.servicio.DestinoForm(null, null, java.time.LocalDate.now()));
        } else {
            model.addAttribute("miSolicitud", solicitudes.miSolicitudActiva(actual).orElse(null));
        }
        return "objeto";
    }

    @GetMapping("/catalogo")
    public String catalogo(@RequestParam(required = false) Categoria categoria,
                           @RequestParam(required = false) String lugar,
                           @RequestParam(required = false) String q,
                           @RequestParam(defaultValue = "recientes") String orden,
                           Model model) {
        List<ObjetoEncontrado> lista = new ArrayList<>(servicio.catalogo(categoria, lugar, q));
        switch (orden) {
            case "antiguos" -> lista.sort(Comparator.comparing(ObjetoEncontrado::getFechaHallazgo).thenComparing(ObjetoEncontrado::getCodigo));
            case "categoria" -> lista.sort(Comparator.comparing((ObjetoEncontrado o) -> o.getCategoria().getEtiqueta()).thenComparing(ObjetoEncontrado::getFechaHallazgo, Comparator.reverseOrder()));
            default -> orden = "recientes";
        }
        model.addAttribute("objetos", lista);
        model.addAttribute("orden", orden);
        model.addAttribute("diasAlerta", diasAlerta);
        model.addAttribute("q", q);
        model.addAttribute("categorias", Categoria.values());
        model.addAttribute("lugares", servicio.lugaresDisponibles());
        model.addAttribute("categoriaSel", categoria);
        model.addAttribute("lugarSel", lugar);
        return "catalogo";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }

    private static boolean esOperador() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
    }
}
