package pe.edu.idat.biblioteca.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas unitarias del servicio JWT: emisión, tipo de token y validación.
 */
class JwtServiceTest {

    private JwtService jwtService;
    private UserDetails admin;
    private UserDetails usuario;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        String secreto = Base64.getEncoder()
                .encodeToString("clave-super-secreta-para-pruebas-jwt-2026".getBytes());
        ReflectionTestUtils.setField(jwtService, "secretKey", secreto);
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 3_600_000L);
        ReflectionTestUtils.setField(jwtService, "refreshExpirationMs", 604_800_000L);

        admin = User.withUsername("admin@idat.edu.pe").password("x").authorities("ROLE_ADMIN").build();
        usuario = User.withUsername("usuario@idat.edu.pe").password("x").authorities("ROLE_USUARIO").build();
    }

    @Test
    @DisplayName("El access token contiene el usuario, el rol y el tipo ACCESS")
    void generaAccessTokenConClaims() {
        String token = jwtService.generateAccessToken(admin);

        assertThat(jwtService.extractUsername(token)).isEqualTo("admin@idat.edu.pe");
        assertThat(jwtService.extractTokenType(token)).isEqualTo("ACCESS");
        assertThat(jwtService.isTokenValid(token, admin)).isTrue();
    }

    @Test
    @DisplayName("El refresh token se identifica como REFRESH y solo es válido como refresh")
    void generaRefreshTokenDiferenciado() {
        String refresh = jwtService.generateRefreshToken(usuario);
        String access = jwtService.generateAccessToken(usuario);

        assertThat(jwtService.extractTokenType(refresh)).isEqualTo("REFRESH");
        assertThat(jwtService.isRefreshTokenValid(refresh, usuario)).isTrue();
        assertThat(jwtService.isRefreshTokenValid(access, usuario)).isFalse();
    }

    @Test
    @DisplayName("Un access token emitido para otro usuario no es válido")
    void tokenDeOtroUsuarioEsInvalido() {
        String tokenAdmin = jwtService.generateAccessToken(admin);

        assertThat(jwtService.isTokenValid(tokenAdmin, usuario)).isFalse();
    }

    @Test
    @DisplayName("La expiración configurada se expone para la respuesta de login")
    void exponeExpiracionDelAccessToken() {
        assertThat(jwtService.getJwtExpirationMs()).isEqualTo(3_600_000L);
    }
}
