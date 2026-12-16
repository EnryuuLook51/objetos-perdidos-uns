package pe.edu.uns.objetosperdidos.servicio;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.uns.objetosperdidos.dominio.FotoObjeto;
import pe.edu.uns.objetosperdidos.dominio.ObjetoEncontrado;
import pe.edu.uns.objetosperdidos.repositorio.FotoRepositorio;
import pe.edu.uns.objetosperdidos.repositorio.ObjetoRepositorio;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

/**
 * Fotos de los objetos. La imagen subida se decodifica y se vuelve a codificar como JPEG
 * (maximo 1200 px por lado): asi solo se guardan imagenes validas, sin metadatos (ubicacion GPS, etc.).
 */
@Service
public class FotoServicio {

    public static final long TAMANO_MAXIMO = 5L * 1024 * 1024;
    private static final int LADO_MAXIMO = 1200;

    private final FotoRepositorio fotos;
    private final ObjetoRepositorio objetos;

    public FotoServicio(FotoRepositorio fotos, ObjetoRepositorio objetos) {
        this.fotos = fotos;
        this.objetos = objetos;
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public void guardar(String codigoObjeto, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return;
        }
        try {
            guardar(codigoObjeto, archivo.getBytes());
        } catch (IOException e) {
            throw new FotoInvalidaException("No se pudo leer la foto.");
        }
    }

    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public void guardar(String codigoObjeto, byte[] contenido) {
        if (contenido.length > TAMANO_MAXIMO) {
            throw new FotoInvalidaException("La foto supera los 5 MB.");
        }
        guardarJpeg(codigoObjeto, normalizar(contenido));
    }

    /** Guarda una foto ya normalizada con {@link #normalizar(byte[])}. */
    @PreAuthorize("hasRole('OPERADOR')")
    @Transactional
    public void guardarJpeg(String codigoObjeto, byte[] jpeg) {
        ObjetoEncontrado objeto = objetos.findByCodigo(codigoObjeto)
                .orElseThrow(() -> new ObjetoNoEncontradoException(codigoObjeto));
        FotoObjeto foto = fotos.findByObjetoId(objeto.getId()).orElse(null);
        if (foto == null) {
            fotos.save(new FotoObjeto(objeto.getId(), "image/jpeg", jpeg));
        } else {
            foto.reemplazar("image/jpeg", jpeg);
        }
        objeto.marcarConFoto();
    }

    @Transactional(readOnly = true)
    public Optional<FotoObjeto> de(String codigoObjeto) {
        return objetos.findByCodigo(codigoObjeto).flatMap(o -> fotos.findByObjetoId(o.getId()));
    }

    /** Valida la imagen y la convierte a JPEG sin metadatos; lanza FotoInvalidaException si no es valida. */
    public static byte[] normalizar(byte[] contenido) {
        if (contenido.length > TAMANO_MAXIMO) {
            throw new FotoInvalidaException("La foto supera los 5 MB.");
        }
        BufferedImage original;
        try {
            original = ImageIO.read(new ByteArrayInputStream(contenido));
        } catch (IOException | RuntimeException e) {
            original = null;
        }
        if (original == null) {
            throw new FotoInvalidaException("El archivo no es una imagen JPG o PNG válida.");
        }
        double escala = Math.min(1.0, (double) LADO_MAXIMO / Math.max(original.getWidth(), original.getHeight()));
        int ancho = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int alto = Math.max(1, (int) Math.round(original.getHeight() * escala));
        BufferedImage rgb = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        g.drawImage(original, 0, 0, ancho, alto, null);
        g.dispose();
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream();
             ImageOutputStream ios = ImageIO.createImageOutputStream(salida)) {
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.85f);
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), param);
            writer.dispose();
            ios.flush();
            return salida.toByteArray();
        } catch (IOException e) {
            throw new FotoInvalidaException("No se pudo procesar la foto.");
        }
    }
}
