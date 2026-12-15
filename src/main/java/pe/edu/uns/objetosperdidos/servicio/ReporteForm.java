package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import pe.edu.uns.objetosperdidos.dominio.Categoria;

import java.time.LocalDate;

public class ReporteForm {

    @NotBlank(message = "Describe el objeto que perdiste")
    @Size(max = 150, message = "Máximo 150 caracteres")
    private String descripcion;

    @NotNull(message = "Selecciona una categoría")
    private Categoria categoria;

    @NotNull(message = "Indica cuándo lo perdiste")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaPerdida;

    @NotBlank(message = "Indica dónde crees que lo perdiste")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String lugarAproximado;

    @Size(max = 100, message = "Máximo 100 caracteres")
    private String contacto;

    public ReporteForm() {
    }

    public ReporteForm(String descripcion, Categoria categoria, LocalDate fechaPerdida, String lugarAproximado, String contacto) {
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.fechaPerdida = fechaPerdida;
        this.lugarAproximado = lugarAproximado;
        this.contacto = contacto;
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public LocalDate getFechaPerdida() { return fechaPerdida; }
    public void setFechaPerdida(LocalDate fechaPerdida) { this.fechaPerdida = fechaPerdida; }
    public String getLugarAproximado() { return lugarAproximado; }
    public void setLugarAproximado(String lugarAproximado) { this.lugarAproximado = lugarAproximado; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
}
