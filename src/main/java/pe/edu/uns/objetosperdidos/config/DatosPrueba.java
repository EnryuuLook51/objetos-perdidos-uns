package pe.edu.uns.objetosperdidos.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.servicio.DevolucionForm;
import pe.edu.uns.objetosperdidos.servicio.NuevoObjetoForm;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;
import pe.edu.uns.objetosperdidos.servicio.ReporteForm;
import pe.edu.uns.objetosperdidos.servicio.ReporteServicio;

import java.time.LocalDate;

/**
 * Carga datos ficticios del piloto solo cuando la base de datos esta vacia:
 * objetos en varios lugares del campus y algunas devoluciones, para que el panel muestre indicadores.
 */
@Component
@Order(10)
@ConditionalOnProperty(name = "app.datos-prueba.cargar", havingValue = "true")
public class DatosPrueba implements CommandLineRunner {

    private final ObjetoRepositorio objetos;
    private final ObjetoServicio servicio;
    private final ReporteServicio reportes;

    public DatosPrueba(ObjetoRepositorio objetos, ObjetoServicio servicio, ReporteServicio reportes) {
        this.objetos = objetos;
        this.servicio = servicio;
        this.reportes = reportes;
    }

    @Override
    public void run(String... args) {
        if (objetos.count() > 0) {
            return;
        }
        LocalDate hoy = LocalDate.now();
        try {
            como("operador1");
            objeto("Polo deportivo azul de la selección de fútbol", Categoria.ROPA, 34, "Estadio universitario");
            String calculadora = objeto("Calculadora científica Casio fx-991 gris", Categoria.ELECTRONICO, 26, "Biblioteca central");
            String dni = objeto("DNI dentro de funda transparente", Categoria.DOCUMENTO, 24, "Comedor universitario");
            objeto("Paraguas negro plegable", Categoria.OTRO, 21, "Pabellón de Ingeniería");
            String usb = objeto("Memoria USB Kingston 32 GB azul", Categoria.ELECTRONICO, 19, "Laboratorio de Cómputo 2");
            objeto("Lentes de medida con estuche marrón", Categoria.OTRO, 17, "Auditorio central");
            como("operador2");
            String chompa = objeto("Chompa gris con capucha talla S", Categoria.ROPA, 15, "Gimnasio universitario");
            objeto("Libro «Ingeniería de Software» de Pressman", Categoria.UTIL_ESCOLAR, 12, "Biblioteca central");
            String audifonos = objeto("Audífonos inalámbricos blancos en estuche", Categoria.ELECTRONICO, 10, "Comedor universitario");
            objeto("Tomatodo metálico verde con stickers", Categoria.OTRO, 8, "Pabellón de Ingeniería");
            como("operador1");
            objeto("Calculadora científica Casio fx-991 gris (segunda)", Categoria.ELECTRONICO, 7, "Aula 105 - Pabellón de Ciencias");
            objeto("Carné universitario a nombre ficticio", Categoria.DOCUMENTO, 5, "Comedor universitario");
            objeto("Casaca azul talla M", Categoria.ROPA, 4, "Pabellón de Ingeniería");
            objeto("Llavero con tres llaves y USB", Categoria.LLAVES, 3, "Biblioteca central");
            objeto("Cargador de laptop Lenovo 65 W", Categoria.ELECTRONICO, 2, "Laboratorio de Cómputo 2");
            objeto("Cuaderno de Sistemas de Información II", Categoria.UTIL_ESCOLAR, 1, "Aula 201 - Pabellón de Ingeniería");
            objeto("Llave de casillero n.° 48 con cinta roja", Categoria.LLAVES, 0, "Gimnasio universitario");

            como("operador1");
            servicio.registrarDevolucion(calculadora, new DevolucionForm("0202114501", hoy.minusDays(23)));
            servicio.registrarDevolucion(dni, new DevolucionForm("0202213377", hoy.minusDays(23)));
            como("operador2");
            servicio.registrarDevolucion(usb, new DevolucionForm("0202310842", hoy.minusDays(14)));
            servicio.registrarDevolucion(chompa, new DevolucionForm("0202119020", hoy.minusDays(9)));
            servicio.registrarDevolucion(audifonos, new DevolucionForm("0202405561", hoy.minusDays(2)));

            // Reportes de perdida de la cuenta estudiante (uno con coincidencias y otro sin ellas)
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    "estudiante", null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
            reportes.crear(new ReporteForm("Llavero con llaves de mi casa y una USB", Categoria.LLAVES,
                    hoy.minusDays(4), "Biblioteca central", "estudiante@uns.edu.pe"));
            reportes.crear(new ReporteForm("Mochila negra con laptop HP", Categoria.ELECTRONICO,
                    hoy.minusDays(1), "Comedor universitario", null));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private String objeto(String descripcion, Categoria categoria, int haceDias, String lugar) {
        return servicio.registrarObjeto(new NuevoObjetoForm(descripcion, categoria,
                LocalDate.now().minusDays(haceDias), lugar)).getCodigo();
    }

    private static void como(String operador) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                operador, null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
    }
}
