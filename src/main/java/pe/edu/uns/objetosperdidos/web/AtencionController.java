package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.servicio.*;

import java.time.LocalDate;

/** Funciones del personal de atencion (ROLE_OPERADOR). */
@Controller
@RequestMapping("/atencion")
public class AtencionController {

    private final ObjetoServicio servicio;

    public AtencionController(ObjetoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/objetos/nuevo")
    public String nuevo(Model model) {
        NuevoObjetoForm form = new NuevoObjetoForm();
        form.setFechaHallazgo(LocalDate.now());
        model.addAttribute("form", form);
        model.addAttribute("categorias", Categoria.values());
        return "objeto-nuevo";
    }

    @PostMapping("/objetos")
    public String registrar(@Valid @ModelAttribute("form") NuevoObjetoForm form, BindingResult errores,
                            Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            model.addAttribute("categorias", Categoria.values());
            return "objeto-nuevo";
        }
        ObjetoEncontrado objeto = servicio.registrarObjeto(form);
        redirect.addFlashAttribute("mensaje", "Objeto registrado con código " + objeto.getCodigo() + " y estado Disponible.");
        return "redirect:/catalogo";
    }

    @GetMapping("/objetos/{codigo}/devolucion")
    public String formularioDevolucion(@PathVariable String codigo, Model model) {
        model.addAttribute("objeto", servicio.buscarPorCodigo(codigo));
        model.addAttribute("form", new DevolucionForm(null, LocalDate.now()));
        return "devolucion";
    }

    @PostMapping("/objetos/{codigo}/devolucion")
    public String registrarDevolucion(@PathVariable String codigo,
                                      @Valid @ModelAttribute("form") DevolucionForm form, BindingResult errores,
                                      Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            model.addAttribute("objeto", servicio.buscarPorCodigo(codigo));
            return "devolucion";
        }
        try {
            servicio.registrarDevolucion(codigo, form);
            redirect.addFlashAttribute("mensaje", "Devolución del objeto " + codigo + " registrada. El objeto pasó a Devuelto.");
        } catch (ObjetoNoDisponibleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/atencion/historial";
    }

    @GetMapping("/historial")
    public String historial(Model model) {
        model.addAttribute("devoluciones", servicio.historial());
        return "historial";
    }

    @ExceptionHandler(ObjetoNoEncontradoException.class)
    public String noEncontrado(ObjetoNoEncontradoException e, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", e.getMessage());
        return "redirect:/catalogo";
    }
}
