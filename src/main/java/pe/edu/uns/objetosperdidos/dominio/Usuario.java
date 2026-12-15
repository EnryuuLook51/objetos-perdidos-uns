package pe.edu.uns.objetosperdidos.dominio;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Cuenta de acceso al sistema. La contraseña se guarda cifrada (BCrypt), nunca en texto plano. */
@Entity
@Table(name = "usuario",
       uniqueConstraints = @UniqueConstraint(name = "uk_usuario_nombre", columnNames = "nombre_usuario"))
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_usuario", nullable = false, length = 30)
    private String nombreUsuario;

    @Column(name = "nombre_completo", nullable = false, length = 100)
    private String nombreCompleto;

    @Column(name = "clave_cifrada", nullable = false, length = 100)
    private String claveCifrada;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected Usuario() {
    }

    public Usuario(String nombreUsuario, String nombreCompleto, String claveCifrada, Rol rol) {
        this.nombreUsuario = nombreUsuario;
        this.nombreCompleto = nombreCompleto;
        this.claveCifrada = claveCifrada;
        this.rol = rol;
        this.creadoEn = LocalDateTime.now();
    }

    public void cambiarNombre(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public void cambiarClave(String claveCifrada) {
        this.claveCifrada = claveCifrada;
    }

    /** Iniciales para el avatar: "Lucía Vásquez" -> "LV", "Operador de atención 1" -> "OA". */
    public String getIniciales() {
        StringBuilder ini = new StringBuilder();
        for (String parte : nombreCompleto.trim().split("\\s+")) {
            boolean conector = parte.length() <= 3 && parte.equals(parte.toLowerCase());
            if (!conector && Character.isLetter(parte.charAt(0)) && ini.length() < 2) {
                ini.append(parte.charAt(0));
            }
        }
        return ini.isEmpty() ? nombreUsuario.substring(0, 1).toUpperCase() : ini.toString().toUpperCase();
    }

    public Long getId() { return id; }
    public String getNombreUsuario() { return nombreUsuario; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getClaveCifrada() { return claveCifrada; }
    public Rol getRol() { return rol; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
