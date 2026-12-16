package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.dominio.EstadoSolicitud;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.dominio.SolicitudReclamo;
import pe.edu.uns.objetosperdidos.servicio.*;

import java.util.List;

/** Solicitudes "Es mio": la comunidad reclama un objeto y el personal de atencion la revisa. */
@Controller
public class SolicitudController {

    private final SolicitudServicio servicio;
    private final ObjetoServicio objetos;

    public SolicitudController(SolicitudServicio servicio, ObjetoServicio objetos) {
        this.servicio = servicio;
        this.objetos = objetos;
    }

    @GetMapping("/objetos/{codigo}/reclamar")
    public String formulario(@PathVariable String codigo, Model model, RedirectAttributes redirect) {
        ObjetoEncontrado objeto = objetos.buscarPorCodigo(codigo);
        if (!objeto.estaDisponible()) {
            redirect.addFlashAttribute("error", "Este objeto ya no está disponible para reclamarlo.");
            return "redirect:/objetos/" + codigo;
        }
        var activa = servicio.miSolicitudActiva(objeto);
        if (activa.isPresent()) {
            return "redirect:/solicitudes/" + activa.get().getCodigo();
        }
        model.addAttribute("objeto", objeto);
        model.addAttribute("form", new SolicitudForm());
        return "solicitud-nueva";
    }

    @PostMapping("/objetos/{codigo}/reclamar")
    public String crear(@PathVariable String codigo, @Valid @ModelAttribute("form") SolicitudForm form,
                        BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            model.addAttribute("objeto", objetos.buscarPorCodigo(codigo));
            return "solicitud-nueva";
        }
        try {
            SolicitudReclamo s = servicio.crear(codigo, form);
            redirect.addFlashAttribute("mensaje", "Enviamos tu solicitud " + s.getCodigo()
                    + ". El personal de atención la revisará y te responderá aquí.");
            return "redirect:/solicitudes/" + s.getCodigo();
        } catch (SolicitudInvalidaException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/objetos/" + codigo;
        }
    }

    @GetMapping("/solicitudes")
    public String mias(Model model) {
        model.addAttribute("solicitudes", servicio.mias());
        model.addAttribute("todas", false);
        return "solicitudes";
    }

    @GetMapping("/atencion/solicitudes")
    public String todas(@RequestParam(defaultValue = "pendientes") String ver, Model model) {
        List<SolicitudReclamo> lista = servicio.todas();
        long pendientes = lista.stream().filter(s -> s.getEstado() == EstadoSolicitud.PENDIENTE).count();
        if ("pendientes".equals(ver)) {
            lista = lista.stream().filter(s -> s.getEstado() == EstadoSolicitud.PENDIENTE)
                    .sorted(java.util.Comparator.comparing(SolicitudReclamo::getCreadoEn)).toList();
        } else {
            ver = "todas";
        }
        model.addAttribute("solicitudes", lista);
        model.addAttribute("pendientesTotal", pendientes);
        model.addAttribute("ver", ver);
        model.addAttribute("todas", true);
        return "solicitudes";
    }

    @GetMapping("/solicitudes/{codigo}")
    public String ver(@PathVariable String codigo, Model model) {
        SolicitudReclamo s = servicio.ver(codigo);
        model.addAttribute("solicitud", s);
        model.addAttribute("revision", new RevisionForm());
        return "solicitud";
    }

    @PostMapping("/atencion/solicitudes/{codigo}/aprobar")
    public String aprobar(@PathVariable String codigo, @ModelAttribute RevisionForm form, RedirectAttributes redirect) {
        try {
            servicio.aprobar(codigo, form.getRespuesta());
            redirect.addFlashAttribute("mensaje", "Solicitud " + codigo + " aprobada. Cuando la persona se acerque, registra la entrega.");
        } catch (SolicitudInvalidaException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/solicitudes/" + codigo;
    }

    @PostMapping("/atencion/solicitudes/{codigo}/rechazar")
    public String rechazar(@PathVariable String codigo, @ModelAttribute RevisionForm form, RedirectAttributes redirect) {
        try {
            servicio.rechazar(codigo, form.getRespuesta());
            redirect.addFlashAttribute("mensaje", "Solicitud " + codigo + " rechazada. La persona verá el motivo.");
        } catch (SolicitudInvalidaException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/solicitudes/" + codigo;
    }

    @ExceptionHandler(SolicitudNoEncontradaException.class)
    public String noEncontrada(SolicitudNoEncontradaException e, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", e.getMessage());
        return "redirect:/solicitudes";
    }

    @ExceptionHandler(ObjetoNoEncontradoException.class)
    public String objetoNoEncontrado(ObjetoNoEncontradoException e, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", e.getMessage());
        return "redirect:/catalogo";
    }
}
