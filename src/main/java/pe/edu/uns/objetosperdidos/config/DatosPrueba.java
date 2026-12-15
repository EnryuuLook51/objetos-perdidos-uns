package pe.edu.uns.objetosperdidos.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.servicio.NuevoObjetoForm;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;

import java.time.LocalDate;

/** Carga datos ficticios del piloto solo cuando la base de datos esta vacia. */
@Component
@ConditionalOnProperty(name = "app.datos-prueba.cargar", havingValue = "true")
public class DatosPrueba implements CommandLineRunner {

    private final ObjetoRepositorio objetos;
    private final ObjetoServicio servicio;

    public DatosPrueba(ObjetoRepositorio objetos, ObjetoServicio servicio) {
        this.objetos = objetos;
        this.servicio = servicio;
    }

    @Override
    public void run(String... args) {
        if (objetos.count() > 0) {
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "operador1", null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
        try {
            LocalDate hoy = LocalDate.now();
            servicio.registrarObjeto(new NuevoObjetoForm("Calculadora científica Casio fx-991 gris",
                    Categoria.ELECTRONICO, hoy.minusDays(6), "Biblioteca central"));
            servicio.registrarObjeto(new NuevoObjetoForm("Carné universitario a nombre ficticio",
                    Categoria.DOCUMENTO, hoy.minusDays(4), "Comedor universitario"));
            servicio.registrarObjeto(new NuevoObjetoForm("Casaca azul talla M",
                    Categoria.ROPA, hoy.minusDays(3), "Pabellón de Ingeniería"));
            servicio.registrarObjeto(new NuevoObjetoForm("Llavero con tres llaves y USB",
                    Categoria.LLAVES, hoy.minusDays(2), "Biblioteca central"));
            servicio.registrarObjeto(new NuevoObjetoForm("Cuaderno de Sistemas de Información II",
                    Categoria.UTIL_ESCOLAR, hoy.minusDays(1), "Aula 201 - Pabellón de Ingeniería"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
