package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.uns.objetosperdidos.dominio.EstadoSolicitud;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.dominio.SolicitudReclamo;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.SolicitudRepositorio;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Solicitudes "Es mio": la comunidad reclama un objeto del catalogo describiendo senas propias
 * y el personal de atencion las aprueba o rechaza. La entrega se registra luego como devolucion.
 */
@Service
public class SolicitudServicio {

    private static final EnumSet<EstadoSolicitud> ACTIVAS = EnumSet.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.APROBADA);

    private final SolicitudRepositorio solicitudes;
    private final ObjetoRepositorio objetos;

    public SolicitudServicio(SolicitudRepositorio solicitudes, ObjetoRepositorio objetos) {
        this.solicitudes = solicitudes;
        this.objetos = objetos;
    }

    @PreAuthorize("hasRole('USUARIO')")
    @Transactional
    public SolicitudReclamo crear(String codigoObjeto, SolicitudForm form) {
        ObjetoEncontrado objeto = objetos.findByCodigo(codigoObjeto)
                .orElseThrow(() -> new ObjetoNoEncontradoException(codigoObjeto));
        if (!objeto.estaDisponible()) {
            throw new SolicitudInvalidaException("Este objeto ya no está disponible para reclamarlo.");
        }
        String usuario = usuarioActual();
        if (solicitudes.existsByObjetoIdAndUsuarioAndEstadoIn(objeto.getId(), usuario, ACTIVAS)) {
            throw new SolicitudInvalidaException("Ya tienes una solicitud en curso para este objeto.");
        }
        String contacto = form.getContacto() == null || form.getContacto().isBlank() ? null : form.getContacto().trim();
        SolicitudReclamo s = new SolicitudReclamo("TMP-" + UUID.randomUUID().toString().substring(0, 12), objeto,
                usuario, form.getSenas().trim(), contacto);
        solicitudes.saveAndFlush(s);
        s.asignarCodigo(String.format("SOL-%d-%04d", LocalDate.now().getYear(), s.getId()));
        return s;
    }

    /** Solicitud activa (en revision o aprobada) de la persona conectada para un objeto. */
    @Transactional(readOnly = true)
    public Optional<SolicitudReclamo> miSolicitudActiva(ObjetoEncontrado objeto) {
        String usuario = usuarioActual();
        return solicitudes.findByObjetoIdAndEstadoIn(objeto.getId(), ACTIVAS).stream()
                .filter(s -> s.getUsuario().equals(usuario)).findFirst();
    }

    @Transactional(readOnly = true)
    public List<SolicitudReclamo> mias() {
        return solicitudes.findByUsuarioOrderByCreadoEnDesc(usuarioActual());
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional(readOnly = true)
    public List<SolicitudReclamo> todas() {
        return solicitudes.findAllByOrderByCreadoEnDesc();
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional(readOnly = true)
    public List<SolicitudReclamo> delObjeto(ObjetoEncontrado objeto) {
        return solicitudes.findByObjetoIdOrderByCreadoEnDesc(objeto.getId());
    }

    /** Una solicitud solo la ven quien la hizo y el personal de atencion. */
    @Transactional(readOnly = true)
    public SolicitudReclamo ver(String codigo) {
        SolicitudReclamo s = solicitudes.findByCodigo(codigo).orElseThrow(() -> new SolicitudNoEncontradaException(codigo));
        if (!esOperador() && !s.getUsuario().equals(usuarioActual())) {
            throw new AccessDeniedException("La solicitud pertenece a otra persona");
        }
        return s;
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public SolicitudReclamo aprobar(String codigo, String respuesta) {
        SolicitudReclamo s = pendiente(codigo);
        if (!s.getObjeto().estaDisponible()) {
            throw new SolicitudInvalidaException("El objeto ya no está disponible.");
        }
        String texto = respuesta == null || respuesta.isBlank()
                ? "Acércate a la oficina de atención con tu carné universitario para recoger el objeto." : respuesta.trim();
        s.resolver(EstadoSolicitud.APROBADA, texto, usuarioActual());
        return s;
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public SolicitudReclamo rechazar(String codigo, String respuesta) {
        if (respuesta == null || respuesta.isBlank()) {
            throw new SolicitudInvalidaException("Indica el motivo del rechazo para que la persona lo sepa.");
        }
        SolicitudReclamo s = pendiente(codigo);
        s.resolver(EstadoSolicitud.RECHAZADA, respuesta.trim(), usuarioActual());
        return s;
    }

    @Transactional(readOnly = true)
    public long pendientes() {
        return solicitudes.countByEstado(EstadoSolicitud.PENDIENTE);
    }

    private SolicitudReclamo pendiente(String codigo) {
        SolicitudReclamo s = solicitudes.findByCodigo(codigo).orElseThrow(() -> new SolicitudNoEncontradaException(codigo));
        if (s.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new SolicitudInvalidaException("La solicitud " + codigo + " ya fue revisada.");
        }
        return s;
    }

    private static String usuarioActual() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "sistema";
    }

    private static boolean esOperador() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
    }
}
