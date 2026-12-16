package pe.edu.uns.objetosperdidos.repositorio;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;

import java.util.List;
import java.util.Optional;

public interface ObjetoRepositorio extends JpaRepository<ObjetoEncontrado, Long> {

    Optional<ObjetoEncontrado> findByCodigo(String codigo);

    /** Bloqueo pesimista (SELECT ... FOR UPDATE) para serializar devoluciones del mismo objeto. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from ObjetoEncontrado o where o.codigo = :codigo")
    Optional<ObjetoEncontrado> bloquearPorCodigo(@Param("codigo") String codigo);

    @Query("""
            select o from ObjetoEncontrado o
            where o.estado = :estado
              and (:categoria is null or o.categoria = :categoria)
              and (:lugar is null or lower(o.lugarHallazgo) like lower(concat('%', :lugar, '%')))
              and (:texto is null or lower(o.descripcion) like lower(concat('%', :texto, '%'))
                                  or lower(o.codigo) like lower(concat('%', :texto, '%')))
            order by o.fechaHallazgo desc, o.codigo
            """)
    List<ObjetoEncontrado> buscar(@Param("estado") EstadoObjeto estado,
                                  @Param("categoria") Categoria categoria,
                                  @Param("lugar") String lugar,
                                  @Param("texto") String texto);

    long countByRegistradoPor(String registradoPor);

    List<ObjetoEncontrado> findTop6ByRegistradoPorOrderByRegistradoEnDesc(String registradoPor);

    long countByEstado(EstadoObjeto estado);

    List<ObjetoEncontrado> findByEstadoInOrderByDestinoFechaDesc(java.util.Collection<EstadoObjeto> estados);

    List<ObjetoEncontrado> findTop5ByOrderByRegistradoEnDesc();

    @Query("select o.categoria, count(o) from ObjetoEncontrado o group by o.categoria order by count(o) desc")
    List<Object[]> contarPorCategoria();

    @Query("select o.lugarHallazgo, count(o) from ObjetoEncontrado o group by o.lugarHallazgo order by count(o) desc")
    List<Object[]> contarPorLugar();

    @Query("select distinct o.lugarHallazgo from ObjetoEncontrado o where o.estado = :estado order by o.lugarHallazgo")
    List<String> lugares(@Param("estado") EstadoObjeto estado);
}
