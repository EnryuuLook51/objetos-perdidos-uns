package pe.edu.uns.objetosperdidos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.uns.objetosperdidos.dominio.Usuario;

import java.util.Optional;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombreUsuarioIgnoreCase(String nombreUsuario);

    boolean existsByNombreUsuarioIgnoreCase(String nombreUsuario);
}
