package pe.edu.uns.objetosperdidos.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.EstadoReporte;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.dominio.ReportePerdida;
import pe.edu.uns.objetosperdidos.dominio.Rol;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ReporteRepositorio;
import pe.edu.uns.objetosperdidos.servicio.DevolucionForm;
import pe.edu.uns.objetosperdidos.servicio.NuevoObjetoForm;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;
import pe.edu.uns.objetosperdidos.servicio.ReporteForm;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;
import pe.edu.uns.objetosperdidos.servicio.UsuarioServicio;
import pe.edu.uns.objetosperdidos.servicio.SolicitudServicio;
import pe.edu.uns.objetosperdidos.servicio.SolicitudForm;
import pe.edu.uns.objetosperdidos.servicio.DestinoForm;
import pe.edu.uns.objetosperdidos.repositorio.SolicitudRepositorio;
import pe.edu.uns.objetosperdidos.dominio.SolicitudReclamo;
import pe.edu.uns.objetosperdidos.dominio.EstadoObjeto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Carga datos ficticios del piloto solo cuando la base de datos esta vacia.
 *
 * <p>Simula 16 semanas de operacion de la oficina: los hallazgos se concentran de lunes a viernes
 * (pico a mitad de semana, casi nada el domingo), cada objeto se registra unas horas despues de
 * hallarse y en horario de oficina, y alrededor del 40 % se devuelve entre 1 y 10 dias despues.
 * Se usa una semilla fija para que cada despliegue muestre los mismos datos.
 *
 * <p>Los lugares de pabellones, aulas y auditorios se tomaron de documentos publicos de la UNS
 * (programa de la Semana Nacional de la Ciencia 2023). "Biblioteca central", "Comedor universitario",
 * "Laboratorio de cómputo" y "Losa deportiva" son nombres genericos no confirmados.
 * El formato del codigo de estudiante es ilustrativo.
 */
@Component
@Order(10)
@ConditionalOnProperty(name = "app.datos-prueba.cargar", havingValue = "true")
public class DatosPrueba implements CommandLineRunner {

    private static final int SEMANAS = 16;
    /** Peso de hallazgos por dia de la semana (lunes a domingo). */
    private static final double[] PESO_DIA = {0.9, 1.2, 1.45, 1.2, 0.85, 0.3, 0.05};

    // Lugares confirmados en documentos publicos de la UNS
    private static final String CIVIL = "Pabellón de Ing. Civil - Aula 2";
    private static final String AGRO = "Pabellón de Ing. Agroindustrial - Aula 201";
    private static final String ENERGIA = "Pabellón de Ing. en Energía - Aula E4";
    private static final String CIENCIAS_MULTI = "Facultad de Ciencias - Aula Multimedia";
    private static final String CIENCIAS_AUD = "Facultad de Ciencias - Auditorio 3.er piso";
    private static final String EDUCACION_AUD = "Facultad de Educación y Humanidades - Auditorio";
    private static final String COMUNICACION_AUD = "EP de Comunicación Social - Auditorio";
    private static final String ENFERMERIA_LAB = "Laboratorio de Enfermería Comunitaria";
    // Lugares genericos (no confirmados con una fuente publica)
    private static final String BIBLIOTECA = "Biblioteca central";
    private static final String COMEDOR = "Comedor universitario";
    private static final String LAB_COMPUTO = "Laboratorio de cómputo - Ing. Sistemas";
    private static final String LOSA = "Losa deportiva";

    private static final String[] AULAS = {CIVIL, AGRO, ENERGIA, CIENCIAS_MULTI};
    private static final String[] AUDITORIOS = {CIENCIAS_AUD, EDUCACION_AUD, COMUNICACION_AUD};

    /** Objetos tipicos de una oficina de objetos perdidos universitaria. */
    private static final Object[][] CATALOGO = {
            {"Calculadora científica Casio fx-82 negra", Categoria.ELECTRONICO},
            {"Audífonos con cable blancos", Categoria.ELECTRONICO},
            {"Audífonos inalámbricos negros en estuche", Categoria.ELECTRONICO},
            {"Cargador de celular Samsung tipo C", Categoria.ELECTRONICO},
            {"Cargador de laptop Lenovo 65 W", Categoria.ELECTRONICO},
            {"Memoria USB Kingston 32 GB azul", Categoria.ELECTRONICO},
            {"Memoria USB SanDisk 64 GB roja", Categoria.ELECTRONICO},
            {"Mouse inalámbrico Logitech gris", Categoria.ELECTRONICO},
            {"Power bank Xiaomi 10 000 mAh blanco", Categoria.ELECTRONICO},
            {"Celular Redmi con funda transparente", Categoria.ELECTRONICO},
            {"Calculadora Casio fx-570 azul con tapa", Categoria.ELECTRONICO},
            {"Cable HDMI de 1,5 m enrollado", Categoria.ELECTRONICO},
            {"Smartwatch negro con correa de silicona", Categoria.ELECTRONICO},
            {"DNI dentro de funda transparente", Categoria.DOCUMENTO},
            {"Carné universitario en porta carné verde", Categoria.DOCUMENTO},
            {"Billetera marrón con DNI y carné", Categoria.DOCUMENTO},
            {"Carné de biblioteca y boleta de pago", Categoria.DOCUMENTO},
            {"Licencia de conducir en mica", Categoria.DOCUMENTO},
            {"Fólder con constancia de matrícula", Categoria.DOCUMENTO},
            {"Tarjeta de débito BCP", Categoria.DOCUMENTO},
            {"Chompa gris con capucha talla S", Categoria.ROPA},
            {"Casaca azul marino impermeable talla M", Categoria.ROPA},
            {"Polera negra con logo de la UNS", Categoria.ROPA},
            {"Polo deportivo blanco talla L", Categoria.ROPA},
            {"Gorra negra con visera plana", Categoria.ROPA},
            {"Bufanda tejida color guinda", Categoria.ROPA},
            {"Mandil blanco de laboratorio talla M", Categoria.ROPA},
            {"Lentes de sol con montura carey", Categoria.ROPA},
            {"Reloj de pulsera Casio plateado", Categoria.ROPA},
            {"Mochila negra pequeña marca Totto", Categoria.ROPA},
            {"Casaca jean celeste", Categoria.ROPA},
            {"Cuaderno anillado de Cálculo II", Categoria.UTIL_ESCOLAR},
            {"Cuaderno cuadriculado de Física I", Categoria.UTIL_ESCOLAR},
            {"Libro «Ingeniería de Software» de Pressman", Categoria.UTIL_ESCOLAR},
            {"Libro «Cálculo» de Stewart, 8.ª edición", Categoria.UTIL_ESCOLAR},
            {"Cartuchera azul con lapiceros y corrector", Categoria.UTIL_ESCOLAR},
            {"Juego de escuadras y transportador", Categoria.UTIL_ESCOLAR},
            {"Archivador con separatas de Química General", Categoria.UTIL_ESCOLAR},
            {"Tablero de dibujo A3 con regla T", Categoria.UTIL_ESCOLAR},
            {"Agenda 2026 con tapa morada", Categoria.UTIL_ESCOLAR},
            {"Cuaderno de Sistemas de Información II", Categoria.UTIL_ESCOLAR},
            {"Llave de casillero con cinta roja", Categoria.LLAVES},
            {"Manojo de tres llaves con llavero de peluche", Categoria.LLAVES},
            {"Llave de moto Honda con control", Categoria.LLAVES},
            {"Llavero metálico con dos llaves Yale", Categoria.LLAVES},
            {"Llave de candado pequeña con argolla", Categoria.LLAVES},
            {"Paraguas negro plegable", Categoria.OTRO},
            {"Tomatodo metálico verde con stickers", Categoria.OTRO},
            {"Tomatodo de plástico transparente de 1 L", Categoria.OTRO},
            {"Lentes de medida con estuche marrón", Categoria.OTRO},
            {"Táper con cubiertos dentro de bolsa de tela", Categoria.OTRO},
            {"Termo plateado de acero inoxidable", Categoria.OTRO},
            {"Bolsa de tela con ropa de educación física", Categoria.OTRO},
            {"Estuche de lentes de contacto celeste", Categoria.OTRO},
            {"Pelota de fútbol número 5", Categoria.OTRO},
            {"Raqueta de frontón de madera", Categoria.OTRO},
            {"Frasco de alcohol en gel con llavero", Categoria.OTRO},
    };

    private final ObjetoRepositorio objetos;
    private final DevolucionRepositorio devoluciones;
    private final ReporteRepositorio reportesRepo;
    private final ObjetoServicio servicio;
    private final ReporteServicio reportes;
    private final UsuarioServicio usuarios;
    private final SolicitudServicio solicitudes;
    private final SolicitudRepositorio solicitudesRepo;

    private static final String[] ESTUDIANTES = {"lvasquez", "mrojas", "jcastillo", "estudiante"};
    private static final String[] NOTAS_DONACION = {
            "Donado a la campaña de abrigo de Bienestar Universitario",
            "Entregado a la biblioteca para préstamo a estudiantes",
            "Donado a la parroquia del AA. HH. vecino",
            "Donado al programa de útiles para colegios de Nuevo Chimbote"};
    private static final String[] NOTAS_DESECHO = {
            "Deteriorado por humedad, sin valor de uso",
            "Roto e incompleto; se descartó según la política de custodia",
            "Alimento o envase en mal estado"};

    private final Random azar = new Random(2026);
    private final LocalDateTime ahora = LocalDateTime.now();
    private final LocalDate hoy = ahora.toLocalDate();

    public DatosPrueba(ObjetoRepositorio objetos, DevolucionRepositorio devoluciones, ReporteRepositorio reportesRepo,
                       ObjetoServicio servicio, ReporteServicio reportes, UsuarioServicio usuarios,
                       SolicitudServicio solicitudes, SolicitudRepositorio solicitudesRepo) {
        this.solicitudes = solicitudes;
        this.solicitudesRepo = solicitudesRepo;
        this.objetos = objetos;
        this.devoluciones = devoluciones;
        this.reportesRepo = reportesRepo;
        this.servicio = servicio;
        this.reportes = reportes;
        this.usuarios = usuarios;
    }

    @Override
    public void run(String... args) {
        if (objetos.count() > 0) {
            return;
        }
        usuarios.crearSiNoExiste("lvasquez", "Lucía Vásquez (ficticia)", "uns2026", Rol.USUARIO);
        usuarios.crearSiNoExiste("mrojas", "Miguel Rojas (ficticio)", "uns2026", Rol.USUARIO);
        usuarios.crearSiNoExiste("jcastillo", "Jimena Castillo (ficticia)", "uns2026", Rol.USUARIO);
        try {
            cargarHistorial();
            cargarDestinos();
            cargarReportes();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** Hallazgos de las ultimas 12 semanas, con devoluciones de una parte de ellos. */
    private void cargarHistorial() {
        List<Object[]> bolsa = new ArrayList<>(List.of(CATALOGO));
        Collections.shuffle(bolsa, azar);
        int siguiente = 0;
        for (int dias = SEMANAS * 7 - 1; dias >= 1; dias--) {
            LocalDate fecha = hoy.minusDays(dias);
            double esperado = PESO_DIA[fecha.getDayOfWeek().getValue() - 1] * 0.85;
            int cantidad = (int) Math.floor(esperado + azar.nextDouble() * 0.9 + (azar.nextDouble() < 0.12 ? 1 : 0));
            for (int i = 0; i < cantidad; i++) {
                Object[] item = bolsa.get(siguiente++ % bolsa.size());
                if (siguiente % bolsa.size() == 0) {
                    Collections.shuffle(bolsa, azar);
                }
                registrarConDevolucion((String) item[0], (Categoria) item[1], fecha);
            }
        }
    }

    private void registrarConDevolucion(String descripcion, Categoria categoria, LocalDate fecha) {
        String codigo = objeto(descripcion, categoria, fecha, lugarPara(categoria));
        long diasEnCustodia = ChronoUnit.DAYS.between(fecha, hoy);
        double probabilidad = categoria == Categoria.DOCUMENTO ? 0.8 : 0.5;
        if (diasEnCustodia < 2 || azar.nextDouble() >= probabilidad) {
            return;
        }
        LocalDate entrega = fecha.plusDays(1 + azar.nextInt(10));
        while (entrega.getDayOfWeek() == DayOfWeek.SUNDAY) {
            entrega = entrega.plusDays(1);
        }
        if (entrega.isAfter(hoy) || (entrega.isEqual(hoy) && ahora.getHour() < 10)) {
            return;
        }
        devolver(codigo, entrega);
    }

    private static final String[] SENAS_GENERICAS = {
            "Tiene un sticker pequeño en la parte de atrás y un rayón en una esquina.",
            "Lo dejé después de la clase de la mañana; tiene mis iniciales escritas con plumón.",
            "Dentro había un ticket del comedor y un lapicero azul.",
            "La correa está un poco despegada y tiene una marca de corrector.",
            "Tiene mi nombre en una etiqueta por dentro."};

    /** Objetos sin reclamar por mas de 100 dias: la mayoria ya tuvo destino final (donado o desechado). */
    private void cargarDestinos() {
        for (ObjetoEncontrado o : servicio.catalogo(null, null)) {
            long dias = o.getDiasEnCustodia();
            if (dias < 100 || azar.nextDouble() > 0.75) {
                continue;
            }
            boolean donar = o.getCategoria() != Categoria.OTRO || azar.nextBoolean();
            String nota = donar ? NOTAS_DONACION[azar.nextInt(NOTAS_DONACION.length)] : NOTAS_DESECHO[azar.nextInt(NOTAS_DESECHO.length)];
            LocalDate fecha = o.getFechaHallazgo().plusDays(90 + azar.nextInt(8));
            while (fecha.getDayOfWeek() == DayOfWeek.SUNDAY) {
                fecha = fecha.plusDays(1);
            }
            if (fecha.isAfter(hoy)) {
                fecha = hoy;
            }
            como("operador2");
            servicio.asignarDestino(o.getCodigo(), new DestinoForm(donar ? EstadoObjeto.DONADO : EstadoObjeto.DESECHADO, nota, fecha));
        }
    }

    /** Ocho reportes de cuatro estudiantes: abiertos (con y sin coincidencias), recuperados y uno cerrado. */
    private void cargarReportes() {
        // Objetos recientes que deben seguir disponibles para que los reportes tengan coincidencias
        LocalDate haceDos = diaHabil(2);
        LocalDate haceTres = diaHabil(3);
        String llavero = objeto("Llavero con tres llaves y una USB negra", Categoria.LLAVES, haceTres, BIBLIOTECA,
                "La USB es Kingston de 16 GB y una llave tiene una etiqueta azul que dice «casa»");
        String calculadora = objeto("Calculadora científica Casio fx-991 gris", Categoria.ELECTRONICO, haceDos, CIENCIAS_MULTI,
                "Tiene «M. Rojas» grabado en la tapa trasera");
        String casaca = objeto("Casaca deportiva roja con cierre talla M", Categoria.ROPA, haceDos, LOSA,
                "Iniciales «L.V.» bordadas en el puño izquierdo");
        String audifonos = objeto("Audífonos inalámbricos blancos en estuche", Categoria.ELECTRONICO,
                hoy.getDayOfWeek() == DayOfWeek.SUNDAY ? hoy.minusDays(1) : hoy, COMEDOR,
                "El estuche tiene un sticker de un gato en la parte de abajo");

        // Solicitudes «Es mio» en distintos estados
        solicitud("estudiante", llavero, "Una de las llaves tiene una etiqueta azul que dice casa y la USB es una Kingston.", "estudiante@uns.edu.pe");
        solicitud("lvasquez", casaca, "Tiene mis iniciales L.V. bordadas en el puño izquierdo; la usé en el partido del viernes.", null);
        solicitud("jcastillo", audifonos, "Son blancos, inalámbricos y vienen en su estuche, los dejé en el comedor.", "jcastillo@uns.edu.pe");
        SolicitudReclamo aprobada = solicitud("mrojas", calculadora, "En la tapa de atrás está grabado mi nombre, M. Rojas, con un punzón.", "mrojas@uns.edu.pe");
        como("operador1");
        solicitudes.aprobar(aprobada.getCodigo(), "Coincide con el detalle grabado. Acércate a la oficina de lunes a viernes de 8 a 4 con tu carné.");
        servicio.catalogo(Categoria.ELECTRONICO, null).stream()
                .filter(o -> o.getDescripcion().startsWith("Power bank") || o.getDescripcion().startsWith("Mouse")).findFirst()
                .ifPresent(o -> {
                    SolicitudReclamo r = solicitud("jcastillo", o.getCodigo(), "Es negro y creo que lo perdí en la biblioteca hace unas semanas.", null);
                    como("operador2");
                    solicitudes.rechazar(r.getCodigo(), "Las señas no coinciden: el objeto que tenemos no es negro. Si tienes otra seña, vuelve a intentarlo.");
                });

        reporte("estudiante", "Llavero con llaves de mi casa y una USB", Categoria.LLAVES,
                hoy.minusDays(4), BIBLIOTECA, "estudiante@uns.edu.pe", null);
        reporte("estudiante", "Mochila negra con laptop HP", Categoria.ELECTRONICO,
                hoy.minusDays(1), COMEDOR, null, null);
        reporte("estudiante", "Cuaderno de Estadística con tapa azul", Categoria.UTIL_ESCOLAR,
                hoy.minusDays(30), AGRO, null, EstadoReporte.CERRADO);
        reporte("mrojas", "Calculadora Casio fx-991 gris con mi nombre en la tapa", Categoria.ELECTRONICO,
                hoy.minusDays(3), CIENCIAS_MULTI, "mrojas@uns.edu.pe", null);
        reporte("mrojas", "DNI y carné universitario", Categoria.DOCUMENTO,
                hoy.minusDays(40), COMEDOR, null, EstadoReporte.RESUELTO);
        reporte("lvasquez", "Casaca roja deportiva talla M", Categoria.ROPA,
                hoy.minusDays(3), LOSA, "lvasquez@uns.edu.pe", null);
        reporte("lvasquez", "Lentes de medida con montura negra", Categoria.OTRO,
                hoy.minusDays(22), EDUCACION_AUD, null, EstadoReporte.RESUELTO);
        reporte("jcastillo", "Tomatodo morado con stickers de anime", Categoria.OTRO,
                hoy.minusDays(6), ENERGIA, null, null);
    }

    // ---------------------------------------------------------------- utilidades

    private String lugarPara(Categoria categoria) {
        int r = azar.nextInt(100);
        return switch (categoria) {
            case ELECTRONICO -> r < 35 ? LAB_COMPUTO : r < 60 ? BIBLIOTECA : r < 85 ? elegir(AULAS) : COMEDOR;
            case DOCUMENTO -> r < 45 ? COMEDOR : r < 70 ? BIBLIOTECA : r < 85 ? elegir(AULAS) : elegir(AUDITORIOS);
            case ROPA -> r < 30 ? LOSA : r < 55 ? elegir(AUDITORIOS) : r < 70 ? ENFERMERIA_LAB : elegir(AULAS);
            case UTIL_ESCOLAR -> r < 55 ? elegir(AULAS) : r < 85 ? BIBLIOTECA : elegir(AUDITORIOS);
            case LLAVES -> r < 30 ? LOSA : r < 55 ? BIBLIOTECA : r < 75 ? COMEDOR : elegir(AULAS);
            case OTRO -> r < 30 ? elegir(AULAS) : r < 50 ? COMEDOR : r < 70 ? elegir(AUDITORIOS)
                    : r < 85 ? LOSA : BIBLIOTECA;
        };
    }

    private String elegir(String[] opciones) {
        return opciones[azar.nextInt(opciones.length)];
    }

    private String objeto(String descripcion, Categoria categoria, LocalDate fecha, String lugar) {
        return objeto(descripcion, categoria, fecha, lugar, null);
    }

    private SolicitudReclamo solicitud(String usuario, String codigoObjeto, String senas, String contacto) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
        return solicitudes.crear(codigoObjeto, new SolicitudForm(senas, contacto));
    }

    /** Registra el hallazgo y fija la hora real de registro (horario de oficina, unas horas despues). */
    private String objeto(String descripcion, Categoria categoria, LocalDate fecha, String lugar, String reservado) {
        como(fecha.getDayOfWeek().getValue() <= 3 && azar.nextDouble() < 0.7 ? "operador1"
                : azar.nextDouble() < 0.7 ? "operador2" : "operador1");
        NuevoObjetoForm form = new NuevoObjetoForm(descripcion, categoria, fecha, lugar);
        form.setDetalleReservado(reservado);
        ObjetoEncontrado o = servicio.registrarObjeto(form);
        o.ajustarRegistradoEn(horaOficina(fecha, 8, 17));
        objetos.save(o);
        return o.getCodigo();
    }

    private void devolver(String codigo, LocalDate entrega) {
        if (azar.nextDouble() < 0.35) {
            // Parte de las entregas empezo con una solicitud "Es mio" aprobada (queda como Entregada).
            String quien = ESTUDIANTES[azar.nextInt(ESTUDIANTES.length)];
            SolicitudReclamo sol = solicitud(quien, codigo, SENAS_GENERICAS[azar.nextInt(SENAS_GENERICAS.length)], null);
            como("operador1");
            solicitudes.aprobar(sol.getCodigo(), null);
            SolicitudReclamo s2 = solicitudesRepo.findByCodigo(sol.getCodigo()).orElseThrow();
            s2.ajustarFechas(horaOficina(entrega.minusDays(1 + azar.nextInt(2)), 8, 20), horaOficina(entrega.minusDays(1), 9, 17));
            solicitudesRepo.save(s2);
        }
        como(azar.nextBoolean() ? "operador1" : "operador2");
        String receptor = "02" + String.format("%08d", azar.nextInt(100_000_000));
        Devolucion d = servicio.registrarDevolucion(codigo, new DevolucionForm(receptor, entrega));
        d.ajustarRegistradoEn(horaOficina(entrega, 9, 16));
        devoluciones.save(d);
    }

    private void reporte(String usuario, String descripcion, Categoria categoria, LocalDate perdida,
                         String lugar, String contacto, EstadoReporte estadoFinal) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
        ReportePerdida r = reportes.crear(new ReporteForm(descripcion, categoria, perdida, lugar, contacto));
        r.ajustarCreadoEn(horaOficina(perdida.plusDays(perdida.isBefore(hoy) ? 1 : 0), 8, 20));
        reportesRepo.save(r);
        if (estadoFinal != null) {
            como("operador1");
            reportes.cambiarEstado(r.getCodigo(), estadoFinal);
        }
    }

    /** Un momento del dia entre las horas indicadas, nunca en el futuro. */
    private LocalDateTime horaOficina(LocalDate fecha, int desde, int hasta) {
        LocalDateTime momento = fecha.atTime(LocalTime.of(desde + azar.nextInt(hasta - desde), azar.nextInt(60)));
        return momento.isAfter(ahora) ? ahora.minusMinutes(5 + azar.nextInt(40)) : momento;
    }

    /** El dia habil (lunes a sabado) mas cercano a hace n dias. */
    private LocalDate diaHabil(int haceDias) {
        LocalDate d = hoy.minusDays(haceDias);
        return d.getDayOfWeek() == DayOfWeek.SUNDAY ? d.minusDays(1) : d;
    }

    private static void como(String operador) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                operador, null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
    }
}
