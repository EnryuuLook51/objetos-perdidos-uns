package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "devolucion",
       uniqueConstraints = @UniqueConstraint(name = "uk_devolucion_objeto", columnNames = "objeto_id"))
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Un objeto admite una sola devolucion (restriccion unica en la base de datos). */
    @OneToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "objeto_id", nullable = false)
    private ObjetoEncontrado objeto;

    @Column(name = "codigo_receptor", nullable = false, length = 20)
    private String codigoReceptor;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    @Column(nullable = false, length = 50)
    private String operador;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;

    protected Devolucion() {
    }

    public Devolucion(ObjetoEncontrado objeto, String codigoReceptor, LocalDate fechaEntrega, String operador) {
        this.objeto = objeto;
        this.codigoReceptor = codigoReceptor;
        this.fechaEntrega = fechaEntrega;
        this.operador = operador;
        this.registradoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    /** Solo para la carga de datos historicos del piloto: fija la marca de registro real. */
    public void ajustarRegistradoEn(LocalDateTime momento) {
        this.registradoEn = momento;
    }

    /** Iniciales del operador para el distintivo: "operador1" -> "O1", "maria" -> "MA". */
    public String getIniciales() {
        String letras = operador.replaceAll("[^A-Za-z]", "");
        String digitos = operador.replaceAll("\\D", "");
        String base = letras.isEmpty() ? operador : letras;
        String ini = digitos.isEmpty() ? base.substring(0, Math.min(2, base.length()))
                : base.substring(0, 1) + digitos.substring(Math.max(0, digitos.length() - 2));
        return ini.toUpperCase();
    }

    public ObjetoEncontrado getObjeto() { return objeto; }
    public String getCodigoReceptor() { return codigoReceptor; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public String getOperador() { return operador; }
    public LocalDateTime getRegistradoEn() { return registradoEn; }
}
