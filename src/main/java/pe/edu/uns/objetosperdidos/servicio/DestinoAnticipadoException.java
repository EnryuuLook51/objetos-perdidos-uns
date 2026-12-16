package pe.edu.uns.objetosperdidos.servicio;

/** Se intento donar o desechar un objeto antes de cumplir el plazo de custodia. */
public class DestinoAnticipadoException extends RuntimeException {
    public DestinoAnticipadoException(int dias) {
        super("Solo se puede donar o desechar un objeto después de " + dias + " días sin ser reclamado.");
    }
}
