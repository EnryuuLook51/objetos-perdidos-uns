package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cambio de contraseña desde el perfil propio. */
public class ClaveForm {

    @NotBlank(message = "Ingrese su contraseña actual")
    private String actual;

    @NotBlank(message = "Ingrese la nueva contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String nueva;

    @NotBlank(message = "Repita la nueva contraseña")
    private String confirmacion;

    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isConfirmacionValida() {
        return nueva == null || nueva.equals(confirmacion);
    }

    public String getActual() { return actual; }
    public void setActual(String actual) { this.actual = actual; }
    public String getNueva() { return nueva; }
    public void setNueva(String nueva) { this.nueva = nueva; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
