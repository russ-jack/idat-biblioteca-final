package pe.edu.idat.biblioteca.service.external;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import pe.edu.idat.biblioteca.exception.BusinessRuleException;

import java.util.List;
import java.util.Map;

/**
 * Servicio Externo #3 (Alumno 3) - Consumo SÍNCRONO con RestTemplate.
 * Consulta el calendario de feriados nacionales del Perú (Nager.Date API)
 * para verificar días no laborables en las fechas de devolución de préstamos.
 */
@Service
public class FeriadosPeruService {

    private final RestTemplate restTemplate;

    public FeriadosPeruService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> obtenerFeriadosPeru(int anio) {
        String url = "https://date.nager.at/api/v3/PublicHolidays/" + anio + "/PE";
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );
            List<Map<String, Object>> feriados = response.getBody() != null ? response.getBody() : List.of();
            return Map.of(
                    "pais", "PE",
                    "anio", anio,
                    "fuente", "Nager.Date Public Holidays API (RestTemplate - Síncrono)",
                    "cantidad", feriados.size(),
                    "feriados", feriados
            );
        } catch (RestClientException ex) {
            throw new BusinessRuleException("Error al consultar la API externa de feriados: " + ex.getMessage());
        }
    }
}
