package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos editables del perfil propio. */
public class PerfilForm {

    @NotBlank(message = "Ingrese su nombre completo")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    public PerfilForm() {
    }

    public PerfilForm(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
}
