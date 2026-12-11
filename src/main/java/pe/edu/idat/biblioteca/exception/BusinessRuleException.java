package pe.edu.idat.biblioteca.exception;

/**
 * Excepción lanzada cuando se incumple una regla de negocio
 * (ej. libro sin stock disponible, préstamo ya devuelto, email duplicado).
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
