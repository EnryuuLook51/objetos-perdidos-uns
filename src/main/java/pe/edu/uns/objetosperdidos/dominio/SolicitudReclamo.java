package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Solicitud "Es mio": una persona de la comunidad indica que un objeto del catalogo le pertenece
 * y describe senas que solo el dueno conoce. El personal la aprueba o rechaza antes de entregarlo.
 */
@Entity
@Table(name = "solicitud_reclamo")
public class SolicitudReclamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "objeto_id", nullable = false)
    private ObjetoEncontrado objeto;

    @Column(nullable = false, length = 50)
    private String usuario;

    @Column(nullable = false, length = 500)
    private String senas;

    @Column(length = 100)
    private String contacto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(length = 300)
    private String respuesta;

    @Column(name = "revisado_por", length = 50)
    private String revisadoPor;

    @Column(name = "revisado_en")
    private LocalDateTime revisadoEn;

    protected SolicitudReclamo() {
    }

    public SolicitudReclamo(String codigoTemporal, ObjetoEncontrado objeto, String usuario, String senas, String contacto) {
        this.codigo = codigoTemporal;
        this.objeto = objeto;
        this.usuario = usuario;
        this.senas = senas;
        this.contacto = contacto;
        this.creadoEn = LocalDateTime.now();
    }

    public void resolver(EstadoSolicitud nuevo, String respuesta, String operador) {
        this.estado = nuevo;
        this.respuesta = respuesta;
        this.revisadoPor = operador;
        this.revisadoEn = LocalDateTime.now();
    }

    /** La entrega se registro como devolucion: se conserva quien aprobo y cuando. */
    public void marcarEntregada() {
        this.estado = EstadoSolicitud.ENTREGADA;
    }

    public void asignarCodigo(String codigo) { this.codigo = codigo; }

    /** Solo para la carga de datos historicos del piloto. */
    public void ajustarFechas(LocalDateTime creado, LocalDateTime revisado) {
        this.creadoEn = creado;
        this.revisadoEn = revisado;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public ObjetoEncontrado getObjeto() { return objeto; }
    public String getUsuario() { return usuario; }
    public String getSenas() { return senas; }
    public String getContacto() { return contacto; }
    public EstadoSolicitud getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public String getRespuesta() { return respuesta; }
    public String getRevisadoPor() { return revisadoPor; }
    public LocalDateTime getRevisadoEn() { return revisadoEn; }
}
