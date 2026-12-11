package pe.edu.idat.biblioteca.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class LibroDto {

    public record LibroRequest(
            @NotBlank(message = "El ISBN es obligatorio")
            @Size(min = 10, max = 20, message = "El ISBN debe tener entre 10 y 20 caracteres")
            String isbn,

            @NotBlank(message = "El título es obligatorio")
            @Size(min = 2, max = 180, message = "El título debe tener entre 2 y 180 caracteres")
            String titulo,

            @NotBlank(message = "El autor es obligatorio")
            @Size(min = 2, max = 120, message = "El autor debe tener entre 2 y 120 caracteres")
            String autor,

            @NotBlank(message = "La editorial es obligatoria")
            @Size(max = 100, message = "La editorial no puede exceder 100 caracteres")
            String editorial,

            @NotNull(message = "El año de publicación es obligatorio")
            @Min(value = 1450, message = "El año de publicación debe ser mayor o igual a 1450")
            Integer anioPublicacion,

            @NotBlank(message = "La categoría es obligatoria")
            @Size(max = 60, message = "La categoría no puede exceder 60 caracteres")
            String categoria,

            @NotNull(message = "El stock total es obligatorio")
            @Min(value = 1, message = "El stock total debe ser al menos 1")
            Integer stockTotal
    ) {}

    public record LibroResponse(
            Long id,
            String isbn,
            String titulo,
            String autor,
            String editorial,
            Integer anioPublicacion,
            String categoria,
            Integer stockTotal,
            Integer stockDisponible,
            Boolean activo,
            LocalDateTime fechaCreacion
    ) {}
}
