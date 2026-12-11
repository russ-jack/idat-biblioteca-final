package pe.edu.idat.biblioteca.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pe.edu.idat.biblioteca.dto.PrestamoDto.DevolucionRequest;
import pe.edu.idat.biblioteca.dto.PrestamoDto.PrestamoRequest;
import pe.edu.idat.biblioteca.dto.PrestamoDto.PrestamoResponse;
import pe.edu.idat.biblioteca.service.PrestamoService;

import java.util.List;

@RestController
@RequestMapping("/api/prestamos")
@Tag(name = "3. Préstamos y Devoluciones", description = "Control transaccional de préstamos, devoluciones e historial")
public class PrestamoController {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar todos los préstamos", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<List<PrestamoResponse>> listarTodos() {
        return ResponseEntity.ok(prestamoService.listarTodos());
    }

    @GetMapping("/mis-prestamos")
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    @Operation(summary = "Consultar historial propio de préstamos (@Query)", description = "Obtiene el historial del usuario autenticado")
    public ResponseEntity<List<PrestamoResponse>> misPrestamos(Authentication authentication) {
        return ResponseEntity.ok(prestamoService.listarHistorialPorEmail(authentication.getName()));
    }

    @GetMapping("/vencidos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar préstamos vencidos (@Query)", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<List<PrestamoResponse>> listarVencidos() {
        return ResponseEntity.ok(prestamoService.listarVencidos());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Registrar nuevo préstamo (@Transactional)", description = "Descuenta stock y registra el préstamo atómicamente. Solo ROLE_ADMIN")
    public ResponseEntity<PrestamoResponse> registrarPrestamo(@Valid @RequestBody PrestamoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(prestamoService.registrarPrestamo(request));
    }

    @PatchMapping("/{id}/devolucion")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Registrar devolución de libro (@Transactional)", description = "Repone el stock del libro y marca DEVUELTO. Solo ROLE_ADMIN")
    public ResponseEntity<PrestamoResponse> registrarDevolucion(
            @PathVariable Long id,
            @RequestBody(required = false) DevolucionRequest request) {
        return ResponseEntity.ok(prestamoService.registrarDevolucion(id, request));
    }
}
