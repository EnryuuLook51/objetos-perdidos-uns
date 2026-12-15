package pe.edu.uns.objetosperdidos.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.edu.uns.objetosperdidos.dominio.Categoria;
import pe.edu.uns.objetosperdidos.servicio.ObjetoServicio;

@Controller
public class CatalogoController {

    private final ObjetoServicio servicio;

    public CatalogoController(ObjetoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/catalogo";
    }

    @GetMapping("/catalogo")
    public String catalogo(@RequestParam(required = false) Categoria categoria,
                           @RequestParam(required = false) String lugar,
                           Model model) {
        model.addAttribute("objetos", servicio.catalogo(categoria, lugar));
        model.addAttribute("categorias", Categoria.values());
        model.addAttribute("lugares", servicio.lugaresDisponibles());
        model.addAttribute("categoriaSel", categoria);
        model.addAttribute("lugarSel", lugar);
        return "catalogo";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}
