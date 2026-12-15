package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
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

    /** Exporta el historial de devoluciones a CSV (se abre directamente en Excel). */
    @GetMapping(value = "/historial.csv")
    public ResponseEntity<byte[]> historialCsv() {
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder csv = new StringBuilder("\uFEFFCódigo;Descripción;Categoría;Lugar del hallazgo;Fecha del hallazgo;Receptor;Fecha de entrega;Operador;Registrado\r\n");
        for (Devolucion d : servicio.historial()) {
            ObjetoEncontrado o = d.getObjeto();
            csv.append(String.join(";", celda(o.getCodigo()), celda(o.getDescripcion()), celda(o.getCategoria().getEtiqueta()),
                    celda(o.getLugarHallazgo()), o.getFechaHallazgo().format(fecha), celda(d.getCodigoReceptor()),
                    d.getFechaEntrega().format(fecha), celda(d.getOperador()), d.getRegistradoEn().format(fechaHora))).append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"historial-devoluciones.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Entrecomilla el valor y neutraliza formulas (=, +, -, @) para que Excel no las ejecute. */
    private static String celda(String valor) {
        String v = valor == null ? "" : valor;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    @ExceptionHandler(ObjetoNoEncontradoException.class)
    public String noEncontrado(ObjetoNoEncontradoException e, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", e.getMessage());
        return "redirect:/catalogo";
    }
}
