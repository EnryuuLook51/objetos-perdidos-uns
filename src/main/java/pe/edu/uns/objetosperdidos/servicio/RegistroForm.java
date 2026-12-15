package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistroForm {

    @NotBlank(message = "Ingrese su nombre completo")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "Ingrese un nombre de usuario")
    @Pattern(regexp = "[A-Za-z0-9._-]{4,30}",
             message = "Entre 4 y 30 caracteres: letras, números, punto, guion o guion bajo")
    private String nombreUsuario;

    @NotBlank(message = "Ingrese una contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String clave;

    @NotBlank(message = "Repita la contraseña")
    private String confirmacion;

    public RegistroForm() {
    }

    public RegistroForm(String nombreCompleto, String nombreUsuario, String clave, String confirmacion) {
        this.nombreCompleto = nombreCompleto;
        this.nombreUsuario = nombreUsuario;
        this.clave = clave;
        this.confirmacion = confirmacion;
    }

    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isConfirmacionValida() {
        return clave == null || clave.equals(confirmacion);
    }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
}
