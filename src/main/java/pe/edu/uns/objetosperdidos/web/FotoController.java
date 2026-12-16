package pe.edu.uns.objetosperdidos.web;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import pe.edu.uns.objetosperdidos.servicio.FotoServicio;

import java.util.concurrent.TimeUnit;

/** Sirve la foto de un objeto a cualquier persona con sesion iniciada. */
@Controller
public class FotoController {

    private final FotoServicio fotos;

    public FotoController(FotoServicio fotos) {
        this.fotos = fotos;
    }

    @GetMapping("/objetos/{codigo}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable String codigo) {
        return fotos.de(codigo)
                .map(f -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(f.getTipo()))
                        .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                        .lastModified(f.getSubidoEn().atZone(java.time.ZoneId.systemDefault()))
                        .header("X-Content-Type-Options", "nosniff")
                        .body(f.getDatos()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
