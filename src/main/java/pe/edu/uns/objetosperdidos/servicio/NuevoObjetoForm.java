package pe.edu.uns.objetosperdidos.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import pe.edu.uns.objetosperdidos.dominio.Categoria;

import java.time.LocalDate;

public class NuevoObjetoForm {

    @NotBlank(message = "Ingrese una descripción")
    @Size(max = 150)
    private String descripcion;

    @NotNull(message = "Seleccione una categoría")
    private Categoria categoria;

    @NotNull(message = "Ingrese la fecha del hallazgo")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaHallazgo;

    @NotBlank(message = "Ingrese el lugar del hallazgo")
    @Size(max = 100)
    private String lugarHallazgo;

    @Size(max = 200, message = "Máximo 200 caracteres")
    private String detalleReservado;

    public NuevoObjetoForm() {
    }

    public NuevoObjetoForm(String descripcion, Categoria categoria, LocalDate fechaHallazgo, String lugarHallazgo) {
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.fechaHallazgo = fechaHallazgo;
        this.lugarHallazgo = lugarHallazgo;
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public LocalDate getFechaHallazgo() { return fechaHallazgo; }
    public void setFechaHallazgo(LocalDate fechaHallazgo) { this.fechaHallazgo = fechaHallazgo; }
    public String getLugarHallazgo() { return lugarHallazgo; }
    public void setLugarHallazgo(String lugarHallazgo) { this.lugarHallazgo = lugarHallazgo; }
    public String getDetalleReservado() { return detalleReservado; }
    public void setDetalleReservado(String detalleReservado) { this.detalleReservado = detalleReservado; }
}
