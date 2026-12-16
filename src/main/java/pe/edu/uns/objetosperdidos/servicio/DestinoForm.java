package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;

import java.time.LocalDate;

/** Destino final de un objeto no reclamado. */
public class DestinoForm {

    @NotNull(message = "Elige el destino")
    private EstadoObjeto destino;

    @NotBlank(message = "Indica a quién se donó o por qué se desechó")
    @Size(max = 200, message = "Máximo 200 caracteres")
    private String nota;

    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    public DestinoForm() {
    }

    public DestinoForm(EstadoObjeto destino, String nota, LocalDate fecha) {
        this.destino = destino;
        this.nota = nota;
        this.fecha = fecha;
    }

    public EstadoObjeto getDestino() { return destino; }
    public void setDestino(EstadoObjeto destino) { this.destino = destino; }
    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
}
