package pe.edu.uns.objetosperdidos.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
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

    public DatosGlobales(ReporteServicio reportes, ObjetoRepositorio objetos, UsuarioRepositorio usuarios) {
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

    @ModelAttribute("reportesAbiertos")
    public Long reportesAbiertos(Authentication auth) {
        boolean operador = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
        return operador ? reportes.abiertos() : null;
    }
}
