package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.*;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;

import java.util.List;
import java.util.UUID;

@Service
public class ObjetoServicio {

    private final ObjetoRepositorio objetos;
    private final DevolucionRepositorio devoluciones;

    public ObjetoServicio(ObjetoRepositorio objetos, DevolucionRepositorio devoluciones) {
        this.objetos = objetos;
        this.devoluciones = devoluciones;
    }

    /** PB-02: solo el personal de atencion registra objetos encontrados. */
    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public ObjetoEncontrado registrarObjeto(NuevoObjetoForm form) {
        String temporal = "TMP-" + UUID.randomUUID().toString().substring(0, 12);
        ObjetoEncontrado objeto = new ObjetoEncontrado(temporal, form.getDescripcion().trim(),
                form.getCategoria(), form.getFechaHallazgo(), form.getLugarHallazgo().trim(), usuarioActual());
        objetos.saveAndFlush(objeto);
        // El codigo se deriva del identificador generado por la base de datos, por lo que es unico.
        objeto.asignarCodigo(String.format("OBJ-%d-%04d", form.getFechaHallazgo().getYear(), objeto.getId()));
        return objeto;
    }

    /** PB-03 y PB-04: catalogo publico, solo objetos disponibles, con filtros opcionales. */
    @Transactional(readOnly = true)
    public List<ObjetoEncontrado> catalogo(Categoria categoria, String lugar) {
        return catalogo(categoria, lugar, null);
    }

    /** Catalogo con busqueda adicional por texto en la descripcion o el codigo. */
    @Transactional(readOnly = true)
    public List<ObjetoEncontrado> catalogo(Categoria categoria, String lugar, String texto) {
        return objetos.buscar(EstadoObjeto.DISPONIBLE, categoria, limpiar(lugar), limpiar(texto));
    }

    /** Devolucion de un objeto, si existe (para la ficha del objeto). */
    @Transactional(readOnly = true)
    public java.util.Optional<Devolucion> devolucionDe(String codigo) {
        return devoluciones.findByObjetoCodigo(codigo);
    }

    private static String limpiar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    @Transactional(readOnly = true)
    public List<String> lugaresDisponibles() {
        return objetos.lugares(EstadoObjeto.DISPONIBLE);
    }

    @Transactional(readOnly = true)
    public ObjetoEncontrado buscarPorCodigo(String codigo) {
        return objetos.findByCodigo(codigo).orElseThrow(() -> new ObjetoNoEncontradoException(codigo));
    }

    /**
     * PB-05 y PB-06: registra la devolucion una sola vez.
     * 1) Bloqueo pesimista de la fila del objeto: el segundo operador espera al primero.
     * 2) Al obtener el bloqueo vuelve a validar el estado y rechaza si ya fue devuelto.
     * 3) La restriccion unica uk_devolucion_objeto y @Version actuan como respaldo en la base de datos.
     */
    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public Devolucion registrarDevolucion(String codigoObjeto, DevolucionForm form) {
        ObjetoEncontrado objeto = objetos.bloquearPorCodigo(codigoObjeto)
                .orElseThrow(() -> new ObjetoNoEncontradoException(codigoObjeto));
        if (!objeto.estaDisponible()) {
            throw new ObjetoNoDisponibleException(codigoObjeto);
        }
        objeto.marcarDevuelto();
        Devolucion devolucion = new Devolucion(objeto, form.getCodigoReceptor().trim().toUpperCase(),
                form.getFechaEntrega(), usuarioActual());
        return devoluciones.saveAndFlush(devolucion);
    }

    /** PB-07: historial de devoluciones solo para el personal autorizado. */
    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional(readOnly = true)
    public List<Devolucion> historial() {
        return devoluciones.findAllByOrderByRegistradoEnDesc();
    }

    private String usuarioActual() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "sistema";
    }
}
