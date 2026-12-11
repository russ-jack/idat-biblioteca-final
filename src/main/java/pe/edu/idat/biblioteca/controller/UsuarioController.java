package pe.edu.idat.biblioteca.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.edu.idat.biblioteca.dto.UsuarioDto.ActualizarRolesRequest;
import pe.edu.idat.biblioteca.dto.UsuarioDto.UsuarioResponse;
import pe.edu.idat.biblioteca.service.UsuarioService;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "4. Usuarios y Roles", description = "Gestión administrativa de cuentas de usuario y asignación de roles")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @Operation(summary = "Listar todos los usuarios", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<List<UsuarioResponse>> listarTodos() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener usuario por ID", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @GetMapping("/por-rol")
    @Operation(summary = "Buscar usuarios por rol (@Query)", description = "Filtra usuarios activos por ROLE_ADMIN o ROLE_USUARIO")
    public ResponseEntity<List<UsuarioResponse>> buscarPorRol(@RequestParam String rol) {
        return ResponseEntity.ok(usuarioService.buscarPorRol(rol));
    }

    @GetMapping("/buscar")
    @Operation(summary = "Buscar usuarios por nombre o código (@Query)", description = "Usa consulta JPQL personalizada")
    public ResponseEntity<List<UsuarioResponse>> buscar(@RequestParam String texto) {
        return ResponseEntity.ok(usuarioService.buscarPorNombreOCodigo(texto));
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Actualizar roles de un usuario", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<UsuarioResponse> actualizarRoles(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarRolesRequest request) {
        return ResponseEntity.ok(usuarioService.actualizarRoles(id, request));
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar cuenta de usuario", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo) {
        return ResponseEntity.ok(usuarioService.cambiarEstado(id, activo));
    }
}
