package pe.edu.uns.objetosperdidos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.uns.objetosperdidos.dominio.EstadoReporte;
import pe.edu.uns.objetosperdidos.dominio.ReportePerdida;

import java.util.List;
import java.util.Optional;

public interface ReporteRepositorio extends JpaRepository<ReportePerdida, Long> {

    List<ReportePerdida> findByUsuarioOrderByCreadoEnDesc(String usuario);

    List<ReportePerdida> findByEstadoOrderByCreadoEnDesc(EstadoReporte estado);

    List<ReportePerdida> findAllByOrderByCreadoEnDesc();

    Optional<ReportePerdida> findByCodigo(String codigo);

    long countByEstado(EstadoReporte estado);
}
