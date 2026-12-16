package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "objeto_encontrado")
public class ObjetoEncontrado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Codigo unico visible para la comunidad, por ejemplo OBJ-2026-0001. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @Column(name = "fecha_hallazgo", nullable = false)
    private LocalDate fechaHallazgo;

    @Column(name = "lugar_hallazgo", nullable = false, length = 100)
    private String lugarHallazgo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoObjeto estado = EstadoObjeto.DISPONIBLE;

    @Column(name = "registrado_por", nullable = false, length = 50)
    private String registradoPor;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;

    /** Detalle que solo ve el personal, para verificar a quien reclama el objeto (no se publica). */
    @Column(name = "detalle_reservado", length = 200)
    private String detalleReservado;

    /** Indica si el objeto tiene foto (la imagen se guarda aparte, en foto_objeto). */
    @Column(name = "con_foto")
    private Boolean conFoto;

    @Column(name = "destino_fecha")
    private LocalDate destinoFecha;

    @Column(name = "destino_nota", length = 200)
    private String destinoNota;

    @Column(name = "destino_por", length = 50)
    private String destinoPor;

    /** Bloqueo optimista: segunda barrera ante actualizaciones simultaneas. */
    @Version
    private Long version;

    protected ObjetoEncontrado() {
    }

    public ObjetoEncontrado(String codigoTemporal, String descripcion, Categoria categoria,
                            LocalDate fechaHallazgo, String lugarHallazgo, String registradoPor) {
        this.codigo = codigoTemporal;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.fechaHallazgo = fechaHallazgo;
        this.lugarHallazgo = lugarHallazgo;
        this.registradoPor = registradoPor;
        this.registradoEn = LocalDateTime.now();
        this.estado = EstadoObjeto.DISPONIBLE;
    }

    /** Dias transcurridos desde el hallazgo (para la politica de custodia). */
    public long getDiasEnCustodia() {
        return java.time.temporal.ChronoUnit.DAYS.between(fechaHallazgo, LocalDate.now());
    }

    public boolean estaDisponible() {
        return estado == EstadoObjeto.DISPONIBLE;
    }

    public void marcarDevuelto() {
        this.estado = EstadoObjeto.DEVUELTO;
    }

    /** Donacion o desecho de un objeto no reclamado. */
    public void asignarDestino(EstadoObjeto destino, String nota, LocalDate fecha, String operador) {
        if (!destino.esDestinoFinal()) {
            throw new IllegalArgumentException("Destino no valido: " + destino);
        }
        this.estado = destino;
        this.destinoNota = nota;
        this.destinoFecha = fecha;
        this.destinoPor = operador;
    }

    public void fijarDetalleReservado(String detalle) {
        this.detalleReservado = detalle == null || detalle.isBlank() ? null : detalle.trim();
    }

    public void marcarConFoto() {
        this.conFoto = Boolean.TRUE;
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getDescripcion() { return descripcion; }
    public Categoria getCategoria() { return categoria; }
    /** Solo para la carga de datos historicos del piloto: fija la marca de registro real. */
    public void ajustarRegistradoEn(LocalDateTime momento) {
        this.registradoEn = momento;
    }

    public LocalDate getFechaHallazgo() { return fechaHallazgo; }
    public String getLugarHallazgo() { return lugarHallazgo; }
    public EstadoObjeto getEstado() { return estado; }
    public String getRegistradoPor() { return registradoPor; }
    public LocalDateTime getRegistradoEn() { return registradoEn; }
    public Long getVersion() { return version; }
    public String getDetalleReservado() { return detalleReservado; }
    public boolean isTieneFoto() { return Boolean.TRUE.equals(conFoto); }
    public LocalDate getDestinoFecha() { return destinoFecha; }
    public String getDestinoNota() { return destinoNota; }
    public String getDestinoPor() { return destinoPor; }
}
