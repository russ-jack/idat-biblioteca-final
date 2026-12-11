package pe.edu.idat.biblioteca.dto;

import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDateTime;
import java.util.Set;

public class UsuarioDto {

    public record UsuarioResponse(
            Long id,
            String codigoUniversitario,
            String nombres,
            String apellidos,
            String email,
            Boolean activo,
            LocalDateTime fechaRegistro,
            Set<String> roles
    ) {}

    public record ActualizarRolesRequest(
            @NotEmpty(message = "Debe asignar al menos un rol")
            Set<String> roles
    ) {}
}
