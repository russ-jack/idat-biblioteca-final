package pe.edu.idat.biblioteca.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.edu.idat.biblioteca.entity.EstadoPrestamo;

import java.time.LocalDate;

public class PrestamoDto {

    public record PrestamoRequest(
            @NotNull(message = "El ID del usuario es obligatorio")
            Long usuarioId,

            @NotNull(message = "El ID del libro es obligatorio")
            Long libroId,

            @NotNull(message = "La fecha de devolución esperada es obligatoria")
            @FutureOrPresent(message = "La fecha de devolución esperada no puede estar en el pasado")
            LocalDate fechaDevolucionEsperada,

            @Size(max = 255, message = "Las observaciones no pueden exceder 255 caracteres")
            String observaciones
    ) {}

    public record DevolucionRequest(
            @Size(max = 255, message = "Las observaciones no pueden exceder 255 caracteres")
            String observaciones
    ) {}

    public record PrestamoResponse(
            Long id,
            Long usuarioId,
            String usuarioNombreCompleto,
            String usuarioEmail,
            Long libroId,
            String libroTitulo,
            String libroIsbn,
            LocalDate fechaPrestamo,
            LocalDate fechaDevolucionEsperada,
            LocalDate fechaDevolucionReal,
            EstadoPrestamo estado,
            String observaciones
    ) {}
}
