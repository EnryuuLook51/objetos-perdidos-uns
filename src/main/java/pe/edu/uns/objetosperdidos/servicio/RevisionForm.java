package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.Size;

/** Respuesta del personal al aprobar o rechazar una solicitud. */
public class RevisionForm {

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String respuesta;

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
}
