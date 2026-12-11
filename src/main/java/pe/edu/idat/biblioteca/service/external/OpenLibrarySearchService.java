package pe.edu.idat.biblioteca.service.external;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Servicio Externo #2 (Alumno 2) - Consumo ASÍNCRONO con WebClient.
 * Busca recomendaciones y títulos bibliográficos en la API externa de Open Library Search.
 */
@Service
public class OpenLibrarySearchService {

    private final WebClient webClient;

    public OpenLibrarySearchService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://openlibrary.org").build();
    }

    public Mono<Map<String, Object>> buscarLibrosExternos(String query) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search.json")
                        .queryParam("q", query)
                        .queryParam("limit", 5)
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .map(data -> Map.of(
                        "consulta", query,
                        "fuente", "Open Library Search API (WebClient - Asíncrono)",
                        "totalResultados", data.getOrDefault("numFound", 0),
                        "resultados", data.getOrDefault("docs", java.util.List.of())
                ));
    }
}
