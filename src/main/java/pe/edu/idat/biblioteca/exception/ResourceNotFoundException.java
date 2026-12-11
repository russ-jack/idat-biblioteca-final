package pe.edu.idat.biblioteca.exception;

/**
 * Excepción lanzada cuando un recurso solicitado (Libro, Usuario, Préstamo, Rol) no existe.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
