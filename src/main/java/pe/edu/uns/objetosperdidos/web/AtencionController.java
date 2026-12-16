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
import org.springframework.web.multipart.MultipartFile;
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
    private final FotoServicio fotos;
    private final SolicitudServicio solicitudes;

    public AtencionController(ObjetoServicio servicio, FotoServicio fotos, SolicitudServicio solicitudes) {
        this.servicio = servicio;
        this.fotos = fotos;
        this.solicitudes = solicitudes;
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
                            @RequestParam(value = "foto", required = false) MultipartFile foto,
                            Model model, RedirectAttributes redirect) {
        // La foto se valida antes de registrar, para no dejar un objeto a medias si no es una imagen valida.
        byte[] jpeg = null;
        if (foto != null && !foto.isEmpty()) {
            try {
                jpeg = FotoServicio.normalizar(foto.getBytes());
            } catch (FotoInvalidaException | java.io.IOException e) {
                model.addAttribute("errorFoto", e instanceof FotoInvalidaException ? e.getMessage() : "No se pudo leer la foto.");
            }
        }
        if (errores.hasErrors() || model.containsAttribute("errorFoto")) {
            model.addAttribute("categorias", Categoria.values());
            return "objeto-nuevo";
        }
        ObjetoEncontrado objeto = servicio.registrarObjeto(form);
        if (jpeg != null) {
            fotos.guardarJpeg(objeto.getCodigo(), jpeg);
        }
        redirect.addFlashAttribute("mensaje", "Objeto registrado con código " + objeto.getCodigo() + " y estado Disponible."
                + (jpeg != null ? " La foto quedó guardada." : ""));
        return "redirect:/objetos/" + objeto.getCodigo();
    }

    /** Agrega o reemplaza la foto de un objeto desde su ficha. */
    @PostMapping("/objetos/{codigo}/foto")
    public String cambiarFoto(@PathVariable String codigo, @RequestParam("foto") MultipartFile foto,
                              RedirectAttributes redirect) {
        if (foto == null || foto.isEmpty()) {
            redirect.addFlashAttribute("error", "Elige una foto JPG o PNG.");
        } else {
            try {
                fotos.guardar(codigo, foto);
                redirect.addFlashAttribute("mensaje", "Foto actualizada.");
            } catch (FotoInvalidaException e) {
                redirect.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/objetos/" + codigo;
    }

    /** Donacion o desecho de un objeto no reclamado tras el plazo de custodia. */
    @PostMapping("/objetos/{codigo}/destino")
    public String destino(@PathVariable String codigo, @Valid @ModelAttribute("destinoForm") DestinoForm form,
                          BindingResult errores, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            redirect.addFlashAttribute("error", errores.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/objetos/" + codigo + "#destino";
        }
        try {
            servicio.asignarDestino(codigo, form);
            redirect.addFlashAttribute("mensaje", "El objeto " + codigo + " quedó como " + form.getDestino().getEtiqueta().toLowerCase()
                    + " y salió del catálogo.");
        } catch (DestinoAnticipadoException | ObjetoNoDisponibleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/objetos/" + codigo;
    }

    @GetMapping("/objetos/{codigo}/devolucion")
    public String formularioDevolucion(@PathVariable String codigo, Model model) {
        ObjetoEncontrado objeto = servicio.buscarPorCodigo(codigo);
        model.addAttribute("objeto", objeto);
        model.addAttribute("form", new DevolucionForm(null, LocalDate.now()));
        model.addAttribute("solicitudes", solicitudes.delObjeto(objeto));
        return "devolucion";
    }

    @PostMapping("/objetos/{codigo}/devolucion")
    public String registrarDevolucion(@PathVariable String codigo,
                                      @Valid @ModelAttribute("form") DevolucionForm form, BindingResult errores,
                                      Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            ObjetoEncontrado objeto = servicio.buscarPorCodigo(codigo);
            model.addAttribute("objeto", objeto);
            model.addAttribute("solicitudes", solicitudes.delObjeto(objeto));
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
        model.addAttribute("destinos", servicio.destinosFinales());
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
