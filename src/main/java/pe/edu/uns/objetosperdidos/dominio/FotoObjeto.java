package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Foto de un objeto encontrado. Se guarda aparte para no cargar los bytes en las listas. */
@Entity
@Table(name = "foto_objeto",
       uniqueConstraints = @UniqueConstraint(name = "uk_foto_objeto", columnNames = "objeto_id"))
public class FotoObjeto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "objeto_id", nullable = false)
    private Long objetoId;

    @Column(name = "tipo", nullable = false, length = 30)
    private String tipo;

    @Lob
    @Column(name = "datos", nullable = false)
    private byte[] datos;

    @Column(name = "subido_en", nullable = false)
    private LocalDateTime subidoEn;

    protected FotoObjeto() {
    }

    public FotoObjeto(Long objetoId, String tipo, byte[] datos) {
        this.objetoId = objetoId;
        reemplazar(tipo, datos);
    }

    public void reemplazar(String tipo, byte[] datos) {
        this.tipo = tipo;
        this.datos = datos;
        this.subidoEn = LocalDateTime.now();
    }

    public Long getObjetoId() { return objetoId; }
    public String getTipo() { return tipo; }
    public byte[] getDatos() { return datos; }
    public LocalDateTime getSubidoEn() { return subidoEn; }
}
