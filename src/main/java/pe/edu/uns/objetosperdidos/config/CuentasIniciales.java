package pe.edu.uns.objetosperdidos.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import pe.edu.uns.objetosperdidos.dominio.Rol;
import pe.edu.uns.objetosperdidos.servicio.UsuarioServicio;

/** Crea las cuentas ficticias del piloto la primera vez que arranca el sistema. */
@Component
@Order(0)
public class CuentasIniciales implements CommandLineRunner {

    private final UsuarioServicio usuarios;

    public CuentasIniciales(UsuarioServicio usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public void run(String... args) {
        usuarios.crearSiNoExiste("operador1", "Operador de atención 1", "uns2026", Rol.OPERADOR);
        usuarios.crearSiNoExiste("operador2", "Operador de atención 2", "uns2026", Rol.OPERADOR);
        usuarios.crearSiNoExiste("estudiante", "Estudiante de prueba", "uns2026", Rol.USUARIO);
    }
}
