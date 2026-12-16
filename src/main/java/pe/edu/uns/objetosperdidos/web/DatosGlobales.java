package pe.edu.uns.objetosperdidos.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;
import pe.edu.uns.objetosperdidos.dominio.Usuario;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.UsuarioRepositorio;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;

/** Datos que usa la barra lateral en todas las paginas (contador de reportes abiertos para el personal). */
@ControllerAdvice
public class DatosGlobales {

    private final ReporteServicio reportes;
    private final ObjetoRepositorio objetos;

    private final UsuarioRepositorio usuarios;
    private final pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes;

    public DatosGlobales(ReporteServicio reportes, ObjetoRepositorio objetos, UsuarioRepositorio usuarios,
                         pe.edu.uns.objetosperdidos.servicio.SolicitudServicio solicitudes) {
        this.solicitudes = solicitudes;
        this.reportes = reportes;
        this.objetos = objetos;
        this.usuarios = usuarios;
    }

    /** Cuenta conectada, para mostrar su nombre e iniciales en la tarjeta de la barra lateral. */
    @ModelAttribute("cuentaActual")
    public Usuario cuentaActual(Authentication auth) {
        return auth == null ? null : usuarios.findByNombreUsuarioIgnoreCase(auth.getName()).orElse(null);
    }

    @ModelAttribute("totalDisponibles")
    public Long totalDisponibles(Authentication auth) {
        return auth == null ? null : objetos.countByEstado(EstadoObjeto.DISPONIBLE);
    }

    @ModelAttribute("solicitudesPendientes")
    public Long solicitudesPendientes(Authentication auth) {
        boolean operador = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
        return operador ? solicitudes.pendientes() : null;
    }

    @ModelAttribute("reportesAbiertos")
    public Long reportesAbiertos(Authentication auth) {
        boolean operador = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
        return operador ? reportes.abiertos() : null;
    }

    /** Archivo demasiado grande: se vuelve a la pagina anterior con un mensaje claro. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoGrande(RedirectAttributes redirect, jakarta.servlet.http.HttpServletRequest request) {
        redirect.addFlashAttribute("error", "La foto supera los 5 MB. Prueba con una imagen más liviana.");
        String uri = request.getRequestURI();
        return uri.endsWith("/foto") ? "redirect:" + uri.substring(request.getContextPath().length(), uri.length() - 5)
                .replace("/atencion", "") : "redirect:/atencion/objetos/nuevo";
    }
}
