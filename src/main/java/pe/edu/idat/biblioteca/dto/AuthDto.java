package pe.edu.idat.biblioteca.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class AuthDto {

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "Formato de correo inválido")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            String password
    ) {}

    public record RegisterRequest(
            @NotBlank(message = "El código universitario es obligatorio")
            @Size(min = 4, max = 20, message = "El código universitario debe tener entre 4 y 20 caracteres")
            String codigoUniversitario,

            @NotBlank(message = "Los nombres son obligatorios")
            @Size(min = 2, max = 80, message = "Los nombres deben tener entre 2 y 80 caracteres")
            String nombres,

            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(min = 2, max = 80, message = "Los apellidos deben tener entre 2 y 80 caracteres")
            String apellidos,

            @NotBlank(message = "El correo electrónico es obligatorio")
            @Email(message = "Formato de correo inválido")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 6, max = 60, message = "La contraseña debe tener entre 6 y 60 caracteres")
            String password
    ) {}

    public record RefreshTokenRequest(
            @NotBlank(message = "El refresh token es obligatorio")
            String refreshToken
    ) {}

    public record AuthResponse(
            String tokenType,
            String accessToken,
            String refreshToken,
            long expiresInMs,
            String email,
            String nombreCompleto,
            Set<String> roles
    ) {}
}
