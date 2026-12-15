package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Reporte de un objeto perdido hecho por un miembro de la comunidad universitaria. */
@Entity
@Table(name = "reporte_perdida")
public class ReportePerdida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 50)
    private String usuario;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @Column(name = "fecha_perdida", nullable = false)
    private LocalDate fechaPerdida;

    @Column(name = "lugar_aproximado", nullable = false, length = 100)
    private String lugarAproximado;

    @Column(length = 100)
    private String contacto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoReporte estado = EstadoReporte.ABIERTO;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected ReportePerdida() {
    }

    public ReportePerdida(String codigoTemporal, String usuario, String descripcion, Categoria categoria,
                          LocalDate fechaPerdida, String lugarAproximado, String contacto) {
        this.codigo = codigoTemporal;
        this.usuario = usuario;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.fechaPerdida = fechaPerdida;
        this.lugarAproximado = lugarAproximado;
        this.contacto = contacto;
        this.creadoEn = LocalDateTime.now();
    }

    public boolean estaAbierto() {
        return estado == EstadoReporte.ABIERTO;
    }

    public void cambiarEstado(EstadoReporte nuevo) {
        this.estado = nuevo;
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** Solo para la carga de datos historicos del piloto: fija la marca de registro real. */
    public void ajustarCreadoEn(LocalDateTime momento) {
        this.creadoEn = momento;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getUsuario() { return usuario; }
    public String getDescripcion() { return descripcion; }
    public Categoria getCategoria() { return categoria; }
    public LocalDate getFechaPerdida() { return fechaPerdida; }
    public String getLugarAproximado() { return lugarAproximado; }
    public String getContacto() { return contacto; }
    public EstadoReporte getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
