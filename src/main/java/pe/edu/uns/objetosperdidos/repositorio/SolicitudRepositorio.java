package pe.edu.uns.objetosperdidos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.uns.objetosperdidos.dominio.EstadoSolicitud;
import pe.edu.uns.objetosperdidos.dominio.SolicitudReclamo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SolicitudRepositorio extends JpaRepository<SolicitudReclamo, Long> {

    Optional<SolicitudReclamo> findByCodigo(String codigo);

    List<SolicitudReclamo> findByUsuarioOrderByCreadoEnDesc(String usuario);

    List<SolicitudReclamo> findAllByOrderByCreadoEnDesc();

    List<SolicitudReclamo> findByObjetoIdAndEstadoIn(Long objetoId, Collection<EstadoSolicitud> estados);

    List<SolicitudReclamo> findByObjetoIdOrderByCreadoEnDesc(Long objetoId);

    boolean existsByObjetoIdAndUsuarioAndEstadoIn(Long objetoId, String usuario, Collection<EstadoSolicitud> estados);

    long countByEstado(EstadoSolicitud estado);
}
