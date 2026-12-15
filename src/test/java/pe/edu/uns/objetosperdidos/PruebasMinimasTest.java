package pe.edu.uns.objetosperdidos;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.uns.objetosperdidos.dominio.*;
import pe.edu.uns.objetosperdidos.repositorio.DevolucionRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;
import pe.edu.uns.objetosperdidos.servicio.*;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas minimas exigidas por la consigna del producto integrador (P1 a P4). P5 esta en ReinicioTest. */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.DisplayName.class)
class PruebasMinimasTest {

    @Autowired ObjetoServicio servicio;
    @Autowired ObjetoRepositorio objetos;
    @Autowired DevolucionRepositorio devoluciones;
    @Autowired MockMvc mvc;

    @BeforeEach
    void limpiar() {
        devoluciones.deleteAll();
        objetos.deleteAll();
    }

    @AfterEach
    void cerrarSesion() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("P1 Un operador registra un objeto con los datos requeridos: codigo unico y estado Disponible")
    void p1RegistrarObjeto() {
        comoOperador("operador1");
        ObjetoEncontrado a = servicio.registrarObjeto(form("Mochila negra", Categoria.ROPA, "Biblioteca central"));
        ObjetoEncontrado b = servicio.registrarObjeto(form("Celular Samsung", Categoria.ELECTRONICO, "Comedor"));

        assertThat(a.getCodigo()).matches("OBJ-\\d{4}-\\d{4}");
        assertThat(a.getCodigo()).isNotEqualTo(b.getCodigo());
        assertThat(a.getEstado()).isEqualTo(EstadoObjeto.DISPONIBLE);
        assertThat(servicio.catalogo(null, null)).extracting(ObjetoEncontrado::getCodigo)
                .contains(a.getCodigo(), b.getCodigo());
    }

    @Test
    @DisplayName("P2 Una persona filtra el catalogo por categoria o lugar del hallazgo")
    void p2FiltrarCatalogo() throws Exception {
        comoOperador("operador1");
        servicio.registrarObjeto(form("Calculadora", Categoria.ELECTRONICO, "Biblioteca central"));
        servicio.registrarObjeto(form("Carne universitario", Categoria.DOCUMENTO, "Comedor universitario"));
        servicio.registrarObjeto(form("Audifonos", Categoria.ELECTRONICO, "Pabellon de Ingenieria"));
        SecurityContextHolder.clearContext();

        assertThat(servicio.catalogo(Categoria.ELECTRONICO, null)).hasSize(2)
                .allMatch(o -> o.getCategoria() == Categoria.ELECTRONICO);
        assertThat(servicio.catalogo(null, "biblioteca")).hasSize(1)
                .allMatch(o -> o.getLugarHallazgo().equals("Biblioteca central"));
        assertThat(servicio.catalogo(Categoria.DOCUMENTO, "pabellon")).isEmpty();

        // Acceso publico (sin iniciar sesion) a la pagina del catalogo filtrado
        mvc.perform(get("/catalogo").param("categoria", "DOCUMENTO"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Carne universitario")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Calculadora"))));
    }

    @Test
    @DisplayName("P3 Un usuario sin permisos de atencion intenta registrar una devolucion: se rechaza")
    void p3SinPermisos() throws Exception {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("Llaves", Categoria.LLAVES, "Estacionamiento")).getCodigo();

        // Nivel servicio
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "estudiante", null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
        assertThatThrownBy(() -> servicio.registrarDevolucion(codigo, new DevolucionForm("0202012345", LocalDate.now())))
                .isInstanceOf(AccessDeniedException.class);
        SecurityContextHolder.clearContext();

        // Nivel web
        mvc.perform(post("/atencion/objetos/" + codigo + "/devolucion")
                        .with(user("estudiante").roles("USUARIO")).with(csrf())
                        .param("codigoReceptor", "0202012345").param("fechaEntrega", LocalDate.now().toString()))
                .andExpect(status().isForbidden());

        assertThat(objetos.findByCodigo(codigo).orElseThrow().getEstado()).isEqualTo(EstadoObjeto.DISPONIBLE);
        assertThat(devoluciones.count()).isZero();
    }

    @Test
    @DisplayName("P4 Dos operadores confirman simultaneamente la devolucion del mismo objeto: una sola devolucion")
    void p4DevolucionConcurrente() throws Exception {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("Laptop Lenovo", Categoria.ELECTRONICO, "Laboratorio 3")).getCodigo();
        SecurityContextHolder.clearContext();

        int intentos = 2;
        ExecutorService pool = Executors.newFixedThreadPool(intentos);
        CountDownLatch salida = new CountDownLatch(1);
        AtomicInteger exitos = new AtomicInteger();
        AtomicInteger rechazos = new AtomicInteger();
        List<Future<?>> tareas = new java.util.ArrayList<>();
        for (int i = 1; i <= intentos; i++) {
            String operador = "operador" + i;
            String receptor = "REC-000" + i;
            tareas.add(pool.submit(() -> {
                comoOperador(operador);
                try {
                    salida.await();
                    servicio.registrarDevolucion(codigo, new DevolucionForm(receptor, LocalDate.now()));
                    exitos.incrementAndGet();
                } catch (ObjetoNoDisponibleException | org.springframework.dao.DataIntegrityViolationException
                         | org.springframework.orm.ObjectOptimisticLockingFailureException e) {
                    rechazos.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            }));
        }
        salida.countDown(); // ambos operadores confirman al mismo tiempo
        for (Future<?> t : tareas) t.get(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(exitos.get()).isEqualTo(1);
        assertThat(rechazos.get()).isEqualTo(1);
        assertThat(devoluciones.countByObjetoCodigo(codigo)).isEqualTo(1);
        assertThat(servicio.catalogo(null, null)).extracting(ObjetoEncontrado::getCodigo).doesNotContain(codigo);
    }

    @Test
    @DisplayName("P6 Un operador no puede devolver dos veces el mismo objeto en forma secuencial")
    void p6DevolucionRepetida() {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("Tomatodo", Categoria.OTRO, "Gimnasio")).getCodigo();
        servicio.registrarDevolucion(codigo, new DevolucionForm("REC-1", LocalDate.now()));
        assertThatThrownBy(() -> servicio.registrarDevolucion(codigo, new DevolucionForm("REC-2", LocalDate.now())))
                .isInstanceOf(ObjetoNoDisponibleException.class);
        assertThat(devoluciones.findByObjetoCodigo(codigo).orElseThrow().getCodigoReceptor()).isEqualTo("REC-1");
    }

    @Test
    @DisplayName("P7 Un visitante sin sesion no puede abrir el registro de objetos")
    void p7RegistroRequiereSesion() throws Exception {
        mvc.perform(get("/atencion/objetos/nuevo")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    private static NuevoObjetoForm form(String descripcion, Categoria categoria, String lugar) {
        return new NuevoObjetoForm(descripcion, categoria, LocalDate.now().minusDays(1), lugar);
    }

    private static void comoOperador(String nombre) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                nombre, null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
    }
}
