package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.dominio.EstadoReporte;
import pe.edu.uns.objetosperdidos.dominio.ReportePerdida;
import pe.edu.uns.objetosperdidos.dominio.Rol;
import pe.edu.uns.objetosperdidos.dominio.Usuario;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.servicio.ClaveForm;
import pe.edu.uns.objetosperdidos.servicio.ClaveIncorrectaException;
import pe.edu.uns.objetosperdidos.servicio.PerfilForm;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;
import pe.edu.uns.objetosperdidos.servicio.UsuarioServicio;

import java.util.List;

/** Perfil propio: datos de la cuenta, cambio de contraseña y actividad de la persona conectada. */
@Controller
public class PerfilController {

    private final UsuarioServicio usuarios;
    private final ObjetoRepositorio objetos;
    private final DevolucionRepositorio devoluciones;
    private final ReporteServicio reportes;
    private final pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes;

    public PerfilController(UsuarioServicio usuarios, ObjetoRepositorio objetos,
                            DevolucionRepositorio devoluciones, ReporteServicio reportes,
                            pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes) {
        this.solicitudes = solicitudes;
        this.usuarios = usuarios;
        this.objetos = objetos;
        this.devoluciones = devoluciones;
        this.reportes = reportes;
    }

    @GetMapping("/perfil")
    public String perfil(Authentication auth, Model model) {
        Usuario u = usuarios.actual(auth.getName());
        if (!model.containsAttribute("perfilForm")) {
            model.addAttribute("perfilForm", new PerfilForm(u.getNombreCompleto()));
        }
        if (!model.containsAttribute("claveForm")) {
            model.addAttribute("claveForm", new ClaveForm());
        }
        return mostrar(u, model);
    }

    @PostMapping("/perfil/datos")
    public String actualizarDatos(@Valid @ModelAttribute("perfilForm") PerfilForm form, BindingResult errores,
                                  Authentication auth, Model model, RedirectAttributes redir) {
        if (errores.hasErrors()) {
            model.addAttribute("claveForm", new ClaveForm());
            return mostrar(usuarios.actual(auth.getName()), model);
        }
        usuarios.actualizarNombre(auth.getName(), form.getNombreCompleto());
        redir.addFlashAttribute("mensaje", "Tus datos se guardaron.");
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/clave")
    public String cambiarClave(@Valid @ModelAttribute("claveForm") ClaveForm form, BindingResult errores,
                               Authentication auth, Model model, RedirectAttributes redir) {
        if (!errores.hasErrors()) {
            try {
                usuarios.cambiarClave(auth.getName(), form.getActual(), form.getNueva());
                redir.addFlashAttribute("mensaje", "Tu contraseña se cambió. Úsala la próxima vez que ingreses.");
                return "redirect:/perfil";
            } catch (ClaveIncorrectaException e) {
                errores.rejectValue("actual", "incorrecta", e.getMessage());
            }
        }
        Usuario u = usuarios.actual(auth.getName());
        model.addAttribute("perfilForm", new PerfilForm(u.getNombreCompleto()));
        model.addAttribute("seccion", "clave");
        return mostrar(u, model);
    }

    private String mostrar(Usuario u, Model model) {
        model.addAttribute("cuenta", u);
        String nombre = u.getNombreUsuario();
        if (u.getRol() == Rol.OPERADOR) {
            model.addAttribute("objetosRegistrados", objetos.countByRegistradoPor(nombre));
            model.addAttribute("devolucionesRegistradas", devoluciones.countByOperador(nombre));
            model.addAttribute("ultimosObjetos", objetos.findTop6ByRegistradoPorOrderByRegistradoEnDesc(nombre));
            model.addAttribute("ultimasDevoluciones", devoluciones.findTop6ByOperadorOrderByRegistradoEnDesc(nombre));
        } else {
            List<ReportePerdida> mios = reportes.misReportes();
            model.addAttribute("misReportes", mios);
            model.addAttribute("misSolicitudes", solicitudes.mias());
            model.addAttribute("reportesBuscando", mios.stream().filter(r -> r.getEstado() == EstadoReporte.ABIERTO).count());
            model.addAttribute("reportesRecuperados", mios.stream().filter(r -> r.getEstado() == EstadoReporte.RESUELTO).count());
        }
        return "perfil";
    }
}
