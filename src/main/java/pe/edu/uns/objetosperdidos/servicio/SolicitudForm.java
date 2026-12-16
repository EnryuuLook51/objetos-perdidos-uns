package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos de una solicitud "Es mio". */
public class SolicitudForm {

    @NotBlank(message = "Describe alguna seña que solo el dueño conozca")
    @Size(min = 15, max = 500, message = "Escribe entre 15 y 500 caracteres")
    private String senas;

    @Size(max = 100, message = "Máximo 100 caracteres")
    private String contacto;

    public SolicitudForm() {
    }

    public SolicitudForm(String senas, String contacto) {
        this.senas = senas;
        this.contacto = contacto;
    }

    public String getSenas() { return senas; }
    public void setSenas(String senas) { this.senas = senas; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
}
