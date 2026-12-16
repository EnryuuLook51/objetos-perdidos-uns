package pe.edu.uns.objetosperdidos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.uns.objetosperdidos.dominio.FotoObjeto;

import java.util.Optional;

public interface FotoRepositorio extends JpaRepository<FotoObjeto, Long> {

    Optional<FotoObjeto> findByObjetoId(Long objetoId);
}
