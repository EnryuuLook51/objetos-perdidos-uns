package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class DevolucionForm {

    @NotBlank(message = "Ingrese el código del receptor")
    @Pattern(regexp = "[A-Za-z0-9-]{4,20}", message = "Use de 4 a 20 letras, números o guiones")
    private String codigoReceptor;

    @NotNull(message = "Ingrese la fecha de entrega")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEntrega;

    public DevolucionForm() {
    }

    public DevolucionForm(String codigoReceptor, LocalDate fechaEntrega) {
        this.codigoReceptor = codigoReceptor;
        this.fechaEntrega = fechaEntrega;
    }

    public String getCodigoReceptor() { return codigoReceptor; }
    public void setCodigoReceptor(String codigoReceptor) { this.codigoReceptor = codigoReceptor; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
}
