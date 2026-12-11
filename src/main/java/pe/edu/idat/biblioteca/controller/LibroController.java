package pe.edu.idat.biblioteca.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroRequest;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroResponse;
import pe.edu.idat.biblioteca.service.LibroService;

import java.util.List;

@RestController
@RequestMapping("/api/libros")
@Tag(name = "2. Libros (Catálogo)", description = "Consulta y administración del catálogo universitario de libros")
public class LibroController {

    private final LibroService libroService;

    public LibroController(LibroService libroService) {
        this.libroService = libroService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    @Operation(summary = "Listar catálogo completo", description = "Disponible para ADMIN y USUARIO")
    public ResponseEntity<List<LibroResponse>> listarTodos() {
        return ResponseEntity.ok(libroService.listarTodos());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    @Operation(summary = "Obtener libro por ID", description = "Disponible para ADMIN y USUARIO")
    public ResponseEntity<LibroResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(libroService.obtenerPorId(id));
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    @Operation(summary = "Buscar libros por título o autor (@Query)", description = "Usa consulta JPQL personalizada")
    public ResponseEntity<List<LibroResponse>> buscar(@RequestParam String termino) {
        return ResponseEntity.ok(libroService.buscarPorTituloOAutor(termino));
    }

    @GetMapping("/disponibles")
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    @Operation(summary = "Listar libros disponibles por categoría (@Query)", description = "Filtra stock > 0 por categoría")
    public ResponseEntity<List<LibroResponse>> disponiblesPorCategoria(@RequestParam String categoria) {
        return ResponseEntity.ok(libroService.buscarDisponiblesPorCategoria(categoria));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Registrar nuevo libro", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<LibroResponse> registrar(@Valid @RequestBody LibroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(libroService.registrar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar libro existente", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<LibroResponse> actualizar(@PathVariable Long id,
                                                    @Valid @RequestBody LibroRequest request) {
        return ResponseEntity.ok(libroService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Desactivar libro (eliminación lógica)", description = "Solo accesible para ROLE_ADMIN")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        libroService.eliminarLogico(id);
        return ResponseEntity.noContent().build();
    }
}
