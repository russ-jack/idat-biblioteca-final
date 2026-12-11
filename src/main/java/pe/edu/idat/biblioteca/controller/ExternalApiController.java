package pe.edu.idat.biblioteca.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.edu.idat.biblioteca.service.external.FeriadosPeruService;
import pe.edu.idat.biblioteca.service.external.OpenLibraryIsbnService;
import pe.edu.idat.biblioteca.service.external.OpenLibrarySearchService;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/externo")
@PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
@Tag(name = "5. APIs Externas (RestTemplate y WebClient)", description = "Integración con servicios externos (1 servicio por integrante)")
public class ExternalApiController {

    private final OpenLibraryIsbnService openLibraryIsbnService;
    private final OpenLibrarySearchService openLibrarySearchService;
    private final FeriadosPeruService feriadosPeruService;

    public ExternalApiController(OpenLibraryIsbnService openLibraryIsbnService,
                                 OpenLibrarySearchService openLibrarySearchService,
                                 FeriadosPeruService feriadosPeruService) {
        this.openLibraryIsbnService = openLibraryIsbnService;
        this.openLibrarySearchService = openLibrarySearchService;
        this.feriadosPeruService = feriadosPeruService;
    }

    @GetMapping("/isbn/{isbn}")
    @Operation(summary = "Consultar libro por ISBN en Open Library (Síncrono - RestTemplate)",
               description = "Servicio Externo Alumno 1")
    public ResponseEntity<Map<String, Object>> consultarIsbn(@PathVariable String isbn) {
        return ResponseEntity.ok(openLibraryIsbnService.consultarPorIsbn(isbn));
    }

    @GetMapping("/buscar-libros")
    @Operation(summary = "Buscar libros en Open Library Search (Asíncrono - WebClient)",
               description = "Servicio Externo Alumno 2")
    public Mono<ResponseEntity<Map<String, Object>>> buscarLibrosExternos(@RequestParam String q) {
        return openLibrarySearchService.buscarLibrosExternos(q)
                .map(ResponseEntity::ok);
    }

    @GetMapping("/feriados/{anio}")
    @Operation(summary = "Consultar feriados oficiales de Perú (Síncrono - RestTemplate)",
               description = "Servicio Externo Alumno 3: útil para validar fechas de devolución")
    public ResponseEntity<Map<String, Object>> consultarFeriados(@PathVariable int anio) {
        return ResponseEntity.ok(feriadosPeruService.obtenerFeriadosPeru(anio));
    }
}
