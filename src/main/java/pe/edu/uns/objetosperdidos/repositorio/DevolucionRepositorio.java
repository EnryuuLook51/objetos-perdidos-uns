package pe.edu.uns.objetosperdidos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;

import java.util.List;
import java.util.Optional;

public interface DevolucionRepositorio extends JpaRepository<Devolucion, Long> {

    List<Devolucion> findAllByOrderByRegistradoEnDesc();

    Optional<Devolucion> findByObjetoCodigo(String codigo);

    long countByOperador(String operador);

    List<Devolucion> findTop6ByOperadorOrderByRegistradoEnDesc(String operador);

    long countByObjetoCodigo(String codigo);
}
