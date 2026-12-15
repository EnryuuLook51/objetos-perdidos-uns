package pe.edu.uns.objetosperdidos.web;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.uns.objetosperdidos.servicio.RegistroForm;
import pe.edu.uns.objetosperdidos.servicio.UsuarioServicio;
import pe.edu.uns.objetosperdidos.servicio.UsuarioYaExisteException;

/** Registro de cuentas nuevas para la comunidad universitaria (perfil USUARIO). */
@Controller
public class RegistroController {

    private final UsuarioServicio usuarios;

    public RegistroController(UsuarioServicio usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/registro")
    public String formulario(@ModelAttribute("form") RegistroForm form, Authentication auth) {
        return conSesion(auth) ? "redirect:/catalogo" : "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult errores,
                            RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return "registro";
        }
        try {
            usuarios.registrar(form);
        } catch (UsuarioYaExisteException e) {
            errores.rejectValue("nombreUsuario", "duplicado", e.getMessage());
            return "registro";
        }
        redirect.addFlashAttribute("mensaje", "Cuenta creada. Ya puede ingresar con su usuario y contraseña.");
        return "redirect:/login";
    }

    private static boolean conSesion(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
