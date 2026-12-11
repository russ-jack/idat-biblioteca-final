package pe.edu.idat.biblioteca.service.external;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import pe.edu.idat.biblioteca.exception.BusinessRuleException;

import java.util.Map;

/**
 * Servicio Externo #1 (Alumno 1) - Consumo SÍNCRONO con RestTemplate.
 * Consulta la API pública de Open Library para obtener metadatos oficiales de un libro por ISBN.
 */
@Service
public class OpenLibraryIsbnService {

    private final RestTemplate restTemplate;

    public OpenLibraryIsbnService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> consultarPorIsbn(String isbn) {
        String url = "https://openlibrary.org/api/books?bibkeys=ISBN:" + isbn + "&format=json&jscmd=data";
        try {
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response == null || response.isEmpty()) {
                return Map.of(
                        "isbn", isbn,
                        "encontrado", false,
                        "mensaje", "No se encontraron metadatos en Open Library para el ISBN indicado"
                );
            }
            return Map.of(
                    "isbn", isbn,
                    "encontrado", true,
                    "fuente", "Open Library Books API (RestTemplate - Síncrono)",
                    "datos", response
            );
        } catch (RestClientException ex) {
            throw new BusinessRuleException("Error al consultar la API externa de Open Library: " + ex.getMessage());
        }
    }
}
