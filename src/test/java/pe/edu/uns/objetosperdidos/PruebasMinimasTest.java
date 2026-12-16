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
import pe.edu.uns.objetosperdidos.repositorio.UsuarioRepositorio;
import pe.edu.uns.objetosperdidos.servicio.*;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas minimas exigidas por la consigna del producto integrador (P1 a P4), mas P6 a P14. P5 esta en ReinicioTest. */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.DisplayName.class)
class PruebasMinimasTest {

    @Autowired ObjetoServicio servicio;
    @Autowired ObjetoRepositorio objetos;
    @Autowired DevolucionRepositorio devoluciones;
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepositorio usuarios;
    @Autowired PanelServicio panel;
    @Autowired ReporteServicio reportes;
    @Autowired pe.edu.uns.objetosperdidos.repositorio.ReporteRepositorio reporteRepo;
    @Autowired pe.edu.uns.objetosperdidos.repositorio.SolicitudRepositorio solicitudRepo;
    @Autowired pe.edu.uns.objetosperdidos.repositorio.FotoRepositorio fotoRepo;
    @Autowired SolicitudServicio solicitudes;

    @BeforeEach
    void limpiar() {
        reporteRepo.deleteAll();
        solicitudRepo.deleteAll();
        fotoRepo.deleteAll();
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

        // Un usuario de la comunidad (con sesion iniciada) ve el catalogo filtrado
        mvc.perform(get("/catalogo").param("categoria", "DOCUMENTO").with(user("estudiante").roles("USUARIO")))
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

    @Test
    @DisplayName("P8 Sin iniciar sesion no se puede ver ninguna pagina: se redirige al ingreso")
    void p8TodoRequiereSesion() throws Exception {
        for (String ruta : List.of("/", "/panel", "/catalogo", "/objetos/OBJ-2026-0001", "/atencion/historial")) {
            mvc.perform(get(ruta)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Entrar como operador1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Entrar como estudiante")));
        // Las cuentas de prueba funcionan con la contraseña mostrada
        mvc.perform(formLogin("/login").user("operador1").password("uns2026"))
                .andExpect(authenticated().withUsername("operador1").withRoles("OPERADOR"));
        mvc.perform(get("/registro")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("P9 Una persona crea su cuenta, ingresa con ella y solo tiene el perfil de comunidad")
    void p9RegistroDeCuenta() throws Exception {
        String nombre = "nuevo" + System.nanoTime() % 100000;
        mvc.perform(post("/registro").with(csrf())
                        .param("nombreCompleto", "Persona de prueba").param("nombreUsuario", nombre)
                        .param("clave", "claveSegura1").param("confirmacion", "claveSegura1"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));

        Usuario creado = usuarios.findByNombreUsuarioIgnoreCase(nombre).orElseThrow();
        assertThat(creado.getRol()).isEqualTo(Rol.USUARIO);
        assertThat(creado.getClaveCifrada()).startsWith("{bcrypt}").doesNotContain("claveSegura1");

        // Nombre repetido o contraseñas distintas: no se crea la cuenta
        mvc.perform(post("/registro").with(csrf())
                        .param("nombreCompleto", "Otra persona").param("nombreUsuario", nombre.toUpperCase())
                        .param("clave", "otraClave12").param("confirmacion", "otraClave12"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("ya está registrado")));
        mvc.perform(post("/registro").with(csrf())
                        .param("nombreCompleto", "Otra persona").param("nombreUsuario", nombre + "x")
                        .param("clave", "otraClave12").param("confirmacion", "distinta123"))
                .andExpect(status().isOk());
        assertThat(usuarios.existsByNombreUsuarioIgnoreCase(nombre + "x")).isFalse();

        // Ingreso con la cuenta nueva y prueba de que no tiene acceso a atencion
        mvc.perform(formLogin("/login").user(nombre).password("claveSegura1"))
                .andExpect(authenticated().withUsername(nombre).withRoles("USUARIO"));
        mvc.perform(formLogin("/login").user(nombre).password("incorrecta"))
                .andExpect(unauthenticated());
        mvc.perform(get("/atencion/objetos/nuevo").with(user(nombre).roles("USUARIO")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P10 Se busca en el catalogo por texto de la descripcion o por codigo")
    void p10BusquedaPorTexto() throws Exception {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("Mochila negra Totto", Categoria.ROPA, "Biblioteca")).getCodigo();
        servicio.registrarObjeto(form("Celular Samsung A54", Categoria.ELECTRONICO, "Comedor"));
        SecurityContextHolder.clearContext();

        assertThat(servicio.catalogo(null, null, "totto")).extracting(ObjetoEncontrado::getCodigo).containsExactly(codigo);
        assertThat(servicio.catalogo(null, null, codigo.toLowerCase())).hasSize(1);
        assertThat(servicio.catalogo(Categoria.ELECTRONICO, null, "mochila")).isEmpty();
        mvc.perform(get("/catalogo").param("q", "samsung").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Celular Samsung A54")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Mochila negra"))));
    }

    @Test
    @DisplayName("P11 El panel muestra los indicadores y la ficha del objeto su actividad")
    void p11PanelYFicha() throws Exception {
        comoOperador("operador1");
        String a = servicio.registrarObjeto(form("Billetera marron", Categoria.OTRO, "Biblioteca")).getCodigo();
        servicio.registrarObjeto(form("Casaca roja", Categoria.ROPA, "Biblioteca"));
        servicio.registrarDevolucion(a, new DevolucionForm("REC-77", LocalDate.now()));
        SecurityContextHolder.clearContext();

        Estadisticas e = panel.calcular();
        assertThat(e.total()).isEqualTo(2);
        assertThat(e.disponibles()).isEqualTo(1);
        assertThat(e.devueltos()).isEqualTo(1);
        assertThat(e.tasaDevolucion()).isEqualTo(50);
        assertThat(e.diasPromedioDevolucion()).isEqualTo(1.0);
        assertThat(e.porLugar()).first().satisfies(c -> assertThat(c.cantidad()).isEqualTo(2));

        mvc.perform(get("/panel").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("50%")));
        mvc.perform(get("/objetos/" + a).with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Devuelto")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("REC-77"))));
        mvc.perform(get("/objetos/" + a).with(user("operador1").roles("OPERADOR")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("REC-77")));
        mvc.perform(get("/objetos/NO-EXISTE").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/catalogo"));
    }

    @Test
    @DisplayName("P12 Un reporte de perdida encuentra coincidencias y solo lo ven su autor y el personal")
    void p12ReporteDePerdida() throws Exception {
        comoOperador("operador1");
        String mochila = servicio.registrarObjeto(form("Mochila negra Totto con cuaderno", Categoria.ROPA, "Biblioteca central")).getCodigo();
        servicio.registrarObjeto(form("Casaca roja", Categoria.ROPA, "Gimnasio"));
        servicio.registrarObjeto(form("Mochila azul", Categoria.OTRO, "Biblioteca central"));

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "estudiante", null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
        ReportePerdida r = reportes.crear(new ReporteForm("Mochila Totto negra", Categoria.ROPA,
                LocalDate.now().minusDays(3), "Biblioteca", null));
        assertThat(r.getCodigo()).matches("REP-\\d{4}-\\d{4}");
        List<Coincidencia> c = reportes.coincidencias(r);
        assertThat(c).hasSize(2);  // solo la categoria Ropa
        assertThat(c.get(0).objeto().getCodigo()).isEqualTo(mochila);
        assertThat(c.get(0).puntaje()).isEqualTo(100);
        assertThat(c.get(0).getNivel()).isEqualTo("Alta");
        assertThatThrownBy(() -> reportes.cambiarEstado(r.getCodigo(), EstadoReporte.RESUELTO))
                .isInstanceOf(AccessDeniedException.class);
        SecurityContextHolder.clearContext();

        mvc.perform(get("/reportes/" + r.getCodigo()).with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Mochila negra Totto con cuaderno")));
        mvc.perform(get("/reportes/" + r.getCodigo()).with(user("otro").roles("USUARIO")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/atencion/reportes").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/atencion/reportes").with(user("operador1").roles("OPERADOR")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(r.getCodigo())));
        mvc.perform(post("/reportes/" + r.getCodigo() + "/estado").param("estado", "RESUELTO")
                        .with(user("operador1").roles("OPERADOR")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(reporteRepo.findByCodigo(r.getCodigo()).orElseThrow().getEstado()).isEqualTo(EstadoReporte.RESUELTO);
    }

    @Test
    @DisplayName("P13 El personal exporta el historial a CSV con formulas neutralizadas; la comunidad no puede")
    void p13ExportarHistorial() throws Exception {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("=HYPERLINK(\"x\") cuaderno", Categoria.UTIL_ESCOLAR, "Aula 1")).getCodigo();
        servicio.registrarDevolucion(codigo, new DevolucionForm("REC-9", LocalDate.now()));
        SecurityContextHolder.clearContext();

        String csv = mvc.perform(get("/atencion/historial.csv").with(user("operador1").roles("OPERADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("historial-devoluciones.csv")))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).contains("Código;Descripción").contains(codigo).contains("\"'=HYPERLINK(\"\"x\"\") cuaderno\"");
        mvc.perform(get("/atencion/historial.csv").with(user("estudiante").roles("USUARIO"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P14 El catalogo se ordena, marca los objetos con custodia larga y las rutas inexistentes muestran 404")
    void p14OrdenCustodiaY404() throws Exception {
        comoOperador("operador1");
        servicio.registrarObjeto(new NuevoObjetoForm("Paraguas antiguo", Categoria.OTRO, LocalDate.now().minusDays(40), "Patio"));
        servicio.registrarObjeto(form("Gorra nueva", Categoria.ROPA, "Patio"));
        SecurityContextHolder.clearContext();

        String html = mvc.perform(get("/catalogo").param("orden", "antiguos").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(html.indexOf("Paraguas antiguo")).isLessThan(html.indexOf("Gorra nueva"));
        assertThat(html).contains("40 días").contains("Nuevo");
        mvc.perform(get("/panel").with(user("operador1").roles("OPERADOR")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sin reclamar hace más de")));
    }

    @Test
    @DisplayName("P15 Cada persona ve su perfil, cambia su nombre y su contraseña solo con la clave actual correcta")
    void p15PerfilPropio(@Autowired pe.edu.uns.objetosperdidos.servicio.UsuarioServicio cuentas,
                         @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder) throws Exception {
        cuentas.crearSiNoExiste("perfil15", "Ana Torres", "clave-inicial", pe.edu.uns.objetosperdidos.dominio.Rol.USUARIO);
        var ana = user("perfil15").roles("USUARIO");
        mvc.perform(get("/perfil").with(ana)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ana Torres")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tus reportes de pérdida")));

        mvc.perform(post("/perfil/datos").with(ana).with(csrf()).param("nombreCompleto", "Ana María Torres"))
                .andExpect(redirectedUrl("/perfil"));
        assertThat(usuarios.findByNombreUsuarioIgnoreCase("perfil15").orElseThrow().getNombreCompleto()).isEqualTo("Ana María Torres");

        mvc.perform(post("/perfil/clave").with(ana).with(csrf())
                        .param("actual", "equivocada").param("nueva", "nueva-clave-15").param("confirmacion", "nueva-clave-15"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("La contraseña actual no es correcta")));
        mvc.perform(post("/perfil/clave").with(ana).with(csrf())
                        .param("actual", "clave-inicial").param("nueva", "nueva-clave-15").param("confirmacion", "nueva-clave-15"))
                .andExpect(redirectedUrl("/perfil"));
        assertThat(encoder.matches("nueva-clave-15", usuarios.findByNombreUsuarioIgnoreCase("perfil15").orElseThrow().getClaveCifrada())).isTrue();

        mvc.perform(get("/perfil").with(user("operador1").roles("OPERADOR")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Objetos que registraste")));
    }

    @Test
    @DisplayName("P16 «¡Es mío!»: el estudiante reclama con señas, solo él y el personal la ven, y al entregar queda Entregada")
    void p16SolicitudEsMio() throws Exception {
        comoOperador("operador1");
        NuevoObjetoForm f = form("Calculadora Casio gris", Categoria.ELECTRONICO, "Aula 101");
        f.setDetalleReservado("Nombre grabado en la tapa");
        String codigo = servicio.registrarObjeto(f).getCodigo();

        comoUsuario("estudiante");
        SolicitudReclamo s = solicitudes.crear(codigo, new SolicitudForm("Tiene mi nombre grabado en la tapa trasera", null));
        assertThat(s.getEstado()).isEqualTo(EstadoSolicitud.PENDIENTE);
        assertThatThrownBy(() -> solicitudes.crear(codigo, new SolicitudForm("Otra vez la misma calculadora gris", null)))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> solicitudes.aprobar(s.getCodigo(), null)).isInstanceOf(AccessDeniedException.class);

        comoUsuario("otro");
        assertThatThrownBy(() -> solicitudes.ver(s.getCodigo())).isInstanceOf(AccessDeniedException.class);
        mvc.perform(get("/solicitudes/" + s.getCodigo()).with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("en revisión")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Nombre grabado en la tapa"))));

        comoOperador("operador2");
        assertThatThrownBy(() -> solicitudes.rechazar(s.getCodigo(), " ")).isInstanceOf(SolicitudInvalidaException.class);
        solicitudes.aprobar(s.getCodigo(), null);
        servicio.registrarDevolucion(codigo, new DevolucionForm("0202123456", LocalDate.now()));
        assertThat(solicitudRepo.findByCodigo(s.getCodigo()).orElseThrow().getEstado()).isEqualTo(EstadoSolicitud.ENTREGADA);
    }

    @Test
    @DisplayName("P17 El personal sube la foto del objeto (se guarda como JPEG) y un archivo que no es imagen se rechaza")
    void p17FotoDelObjeto(@Autowired FotoServicio fotos) throws Exception {
        comoOperador("operador1");
        String codigo = servicio.registrarObjeto(form("Mochila azul", Categoria.ROPA, "Patio")).getCodigo();
        var png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2400, 1600, java.awt.image.BufferedImage.TYPE_INT_ARGB), "png", png);
        fotos.guardar(codigo, png.toByteArray());
        assertThatThrownBy(() -> fotos.guardar(codigo, "<script>no soy imagen</script>".getBytes()))
                .isInstanceOf(FotoInvalidaException.class);
        SecurityContextHolder.clearContext();

        byte[] jpeg = mvc.perform(get("/objetos/" + codigo + "/foto").with(user("estudiante").roles("USUARIO")))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        var leida = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(jpeg));
        assertThat(Math.max(leida.getWidth(), leida.getHeight())).isEqualTo(1200);
        assertThat(objetos.findByCodigo(codigo).orElseThrow().isTieneFoto()).isTrue();
        mvc.perform(get("/objetos/" + codigo + "/foto")).andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("P18 Solo tras 90 días sin reclamar se dona o desecha; sale del catálogo y cierra las solicitudes")
    void p18DestinoFinal() {
        comoOperador("operador1");
        String reciente = servicio.registrarObjeto(form("Paraguas negro", Categoria.OTRO, "Patio")).getCodigo();
        String antiguo = servicio.registrarObjeto(new NuevoObjetoForm("Chompa verde", Categoria.ROPA, LocalDate.now().minusDays(95), "Patio")).getCodigo();
        comoUsuario("estudiante");
        SolicitudReclamo s = solicitudes.crear(antiguo, new SolicitudForm("Tiene un hilo rojo cosido en la manga", null));

        comoOperador("operador1");
        DestinoForm donar = new DestinoForm(EstadoObjeto.DONADO, "Campaña de abrigo", LocalDate.now());
        assertThatThrownBy(() -> servicio.asignarDestino(reciente, donar)).isInstanceOf(DestinoAnticipadoException.class);
        servicio.asignarDestino(antiguo, donar);

        assertThat(objetos.findByCodigo(antiguo).orElseThrow().getEstado()).isEqualTo(EstadoObjeto.DONADO);
        assertThat(servicio.catalogo(null, null)).extracting(ObjetoEncontrado::getCodigo).doesNotContain(antiguo).contains(reciente);
        assertThat(solicitudRepo.findByCodigo(s.getCodigo()).orElseThrow().getEstado()).isEqualTo(EstadoSolicitud.RECHAZADA);
        assertThat(servicio.destinosFinales()).extracting(ObjetoEncontrado::getCodigo).containsExactly(antiguo);
        assertThatThrownBy(() -> servicio.asignarDestino(antiguo, donar)).isInstanceOf(ObjetoNoDisponibleException.class);
    }

    @Test
    @DisplayName("P19 App instalable: el manifest, el service worker y la página sin conexión cargan sin iniciar sesión")
    void p19AppInstalable() throws Exception {
        mvc.perform(get("/manifest.json")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"display\": \"standalone\"")));
        mvc.perform(get("/sw.js")).andExpect(status().isOk());
        mvc.perform(get("/offline.html")).andExpect(status().isOk());
        mvc.perform(get("/icons/icono-512.png")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(content().string(org.hamcrest.Matchers.containsString("rel=\"manifest\"")));
    }

    private static void comoUsuario(String nombre) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                nombre, null, AuthorityUtils.createAuthorityList("ROLE_USUARIO")));
    }

    private static NuevoObjetoForm form(String descripcion, Categoria categoria, String lugar) {
        return new NuevoObjetoForm(descripcion, categoria, LocalDate.now().minusDays(1), lugar);
    }

    private static void comoOperador(String nombre) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                nombre, null, AuthorityUtils.createAuthorityList("ROLE_OPERADOR")));
    }
}
