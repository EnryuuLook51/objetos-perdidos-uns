package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.EstadoReporte;
import pe.edu.uns.objetosperdidos.dominio.ReportePerdida;
import pe.edu.uns.objetosperdidos.servicio.ReporteForm;
import pe.edu.uns.objetosperdidos.servicio.ReporteNoEncontradoException;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;

import java.time.LocalDate;
import java.util.List;

/** Reportes de objetos perdidos: la comunidad los crea y el personal de atencion les da seguimiento. */
@Controller
public class ReporteController {

    private final ReporteServicio servicio;

    public ReporteController(ReporteServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/reportes")
    public String misReportes(Model model) {
        List<ReportePerdida> lista = servicio.misReportes();
        model.addAttribute("reportes", lista);
        model.addAttribute("coincidencias", servicio.conteoCoincidencias(lista));
        model.addAttribute("todos", false);
        return "reportes";
    }

    @GetMapping("/atencion/reportes")
    public String todos(Model model) {
        List<ReportePerdida> lista = servicio.todos();
        model.addAttribute("reportes", lista);
        model.addAttribute("coincidencias", servicio.conteoCoincidencias(lista));
        model.addAttribute("todos", true);
        return "reportes";
    }

    @GetMapping("/reportes/nuevo")
    public String nuevo(Model model) {
        ReporteForm form = new ReporteForm();
        form.setFechaPerdida(LocalDate.now());
        model.addAttribute("form", form);
        model.addAttribute("categorias", Categoria.values());
        return "reporte-nuevo";
    }

    @PostMapping("/reportes")
    public String crear(@Valid @ModelAttribute("form") ReporteForm form, BindingResult errores, Model model,
                        RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            model.addAttribute("categorias", Categoria.values());
            return "reporte-nuevo";
        }
        ReportePerdida r = servicio.crear(form);
        int encontrados = servicio.coincidencias(r).size();
        redirect.addFlashAttribute("mensaje", encontrados > 0
                ? "Reporte " + r.getCodigo() + " creado. Encontramos " + encontrados + " objeto(s) que podrían ser tuyos."
                : "Reporte " + r.getCodigo() + " creado. Te mostraremos aquí los objetos que coincidan cuando se registren.");
        return "redirect:/reportes/" + r.getCodigo();
    }

    @GetMapping("/reportes/{codigo}")
    public String ver(@PathVariable String codigo, Model model) {
        ReportePerdida r = servicio.ver(codigo);
        model.addAttribute("reporte", r);
        model.addAttribute("coincidencias", servicio.coincidencias(r));
        return "reporte";
    }

    @PostMapping("/reportes/{codigo}/estado")
    public String cambiarEstado(@PathVariable String codigo, @RequestParam EstadoReporte estado,
                                RedirectAttributes redirect) {
        servicio.cambiarEstado(codigo, estado);
        redirect.addFlashAttribute("mensaje", "El reporte " + codigo + " ahora está: " + estado.getEtiqueta() + ".");
        return "redirect:/reportes/" + codigo;
    }

    @ExceptionHandler(ReporteNoEncontradoException.class)
    public String noEncontrado(ReporteNoEncontradoException e, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", e.getMessage());
        return "redirect:/reportes";
    }
}
