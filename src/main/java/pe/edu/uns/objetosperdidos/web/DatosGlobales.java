package pe.edu.uns.objetosperdidos.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;

/** Datos que usa la barra lateral en todas las paginas (contador de reportes abiertos para el personal). */
@ControllerAdvice
public class DatosGlobales {

    private final ReporteServicio reportes;

    public DatosGlobales(ReporteServicio reportes) {
        this.reportes = reportes;
    }

    @ModelAttribute("reportesAbiertos")
    public Long reportesAbiertos(Authentication auth) {
        boolean operador = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
        return operador ? reportes.abiertos() : null;
    }
}
