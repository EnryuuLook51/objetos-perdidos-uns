package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.Rol;
import pe.edu.uns.objetosperdidos.dominio.Usuario;
import pe.edu.uns.objetosperdidos.repositorio.UsuarioRepositorio;

/** Autenticacion contra la tabla usuario y registro de cuentas nuevas de la comunidad universitaria. */
@Service
public class UsuarioServicio implements UserDetailsService {

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;

    public UsuarioServicio(UsuarioRepositorio usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String nombreUsuario) {
        Usuario u = usuarios.findByNombreUsuarioIgnoreCase(nombreUsuario)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return User.withUsername(u.getNombreUsuario())
                .password(u.getClaveCifrada())
                .roles(u.getRol().name())
                .build();
    }

    /** Toda cuenta creada desde el formulario publico recibe el perfil USUARIO (comunidad universitaria). */
    @Transactional
    public Usuario registrar(RegistroForm form) {
        String nombre = form.getNombreUsuario().trim();
        if (usuarios.existsByNombreUsuarioIgnoreCase(nombre)) {
            throw new UsuarioYaExisteException(nombre);
        }
        try {
            return usuarios.saveAndFlush(new Usuario(nombre, form.getNombreCompleto().trim(),
                    encoder.encode(form.getClave()), Rol.USUARIO));
        } catch (DataIntegrityViolationException e) {
            throw new UsuarioYaExisteException(nombre);
        }
    }

    /** Cuenta de la persona que tiene la sesion abierta. */
    @Transactional(readOnly = true)
    public Usuario actual(String nombreUsuario) {
        return usuarios.findByNombreUsuarioIgnoreCase(nombreUsuario)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }

    @Transactional
    public void actualizarNombre(String nombreUsuario, String nombreCompleto) {
        actualGestionado(nombreUsuario).cambiarNombre(nombreCompleto.trim());
    }

    /** Cambia la contraseña solo si la actual es correcta. */
    @Transactional
    public void cambiarClave(String nombreUsuario, String claveActual, String claveNueva) {
        Usuario u = actualGestionado(nombreUsuario);
        if (!encoder.matches(claveActual, u.getClaveCifrada())) {
            throw new ClaveIncorrectaException();
        }
        u.cambiarClave(encoder.encode(claveNueva));
    }

    private Usuario actualGestionado(String nombreUsuario) {
        return usuarios.findByNombreUsuarioIgnoreCase(nombreUsuario)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }

    /** Crea una cuenta si aun no existe (usado para las cuentas ficticias del piloto). */
    @Transactional
    public void crearSiNoExiste(String nombreUsuario, String nombreCompleto, String clave, Rol rol) {
        if (!usuarios.existsByNombreUsuarioIgnoreCase(nombreUsuario)) {
            usuarios.save(new Usuario(nombreUsuario, nombreCompleto, encoder.encode(clave), rol));
        }
    }
}
