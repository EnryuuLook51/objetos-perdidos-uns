package pe.edu.uns.objetosperdidos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.dominio.Devolucion;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.servicio.DevolucionForm;
import pe.edu.uns.objetosperdidos.servicio.NuevoObjetoForm;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** P5: se reinicia la aplicacion despues de una devolucion (dos arranques sobre la misma base H2 en archivo). */
class ReinicioTest {

    @TempDir
    Path carpeta;

    @Test
    @DisplayName("P5 Tras reiniciar, el personal consulta la devolucion y el objeto sigue fuera del catalogo")
    void p5Reinicio() {
        String url = "jdbc:h2:file:" + carpeta.resolve("objetos").toAbsolutePath();
        String codigo;

        try (ConfigurableApplicationContext primero = arrancar(url, "update")) {
            ObjetoServicio servicio = primero.getBean(ObjetoServicio.class);
            comoOperador();
            ObjetoEncontrado objeto = servicio.registrarObjeto(new NuevoObjetoForm("Billetera marron",
                    Categoria.OTRO, LocalDate.now(), "Biblioteca central"));
            codigo = objeto.getCodigo();
            servicio.registrarDevolucion(codigo, new DevolucionForm("0202099999", LocalDate.now()));
            SecurityContextHolder.clearContext();
        }

        try (ConfigurableApplicationContext segundo = arrancar(url, "update")) {
            ObjetoServicio servicio = segundo.getBean(ObjetoServicio.class);
            assertThat(servicio.catalogo(null, null)).extracting(ObjetoEncontrado::getCodigo).doesNotContain(codigo);
            comoOperador();
            assertThat(servicio.historial()).extracting(Devolucion::getObjeto).extracting(ObjetoEncontrado::getCodigo)
                    .containsExactly(codigo);
            assertThat(servicio.historial().get(0).getCodigoReceptor()).isEqualTo("0202099999");
            SecurityContextHolder.clearContext();
        }
    }

    private static ConfigurableApplicationContext arrancar(String url, String ddl) {
        return new SpringApplicationBuilder(ObjetosPerdidosApplication.class)
                // Argumentos de linea de comandos: tienen prioridad sobre application.properties
                .run("--server.port=0", "--spring.datasource.url=" + url,
                        "--spring.jpa.hibernate.ddl-auto=" + ddl, "--app.datos-prueba.cargar=false",
                        "--spring.main.banner-mode=off");
    }

    private static void comoOperador() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "operador1", null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
    }
}
