package pe.edu.idat.biblioteca.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroRequest;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroResponse;
import pe.edu.idat.biblioteca.entity.Libro;
import pe.edu.idat.biblioteca.exception.BusinessRuleException;
import pe.edu.idat.biblioteca.exception.ResourceNotFoundException;
import pe.edu.idat.biblioteca.repository.LibroRepository;

import java.util.List;

/**
 * Servicio de gestión del catálogo de libros universitarios.
 */
@Service
public class LibroService {

    private final LibroRepository libroRepository;

    public LibroService(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    public List<LibroResponse> listarTodos() {
        return libroRepository.findByActivoTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    public LibroResponse obtenerPorId(Long id) {
        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Libro no encontrado con ID: " + id));
        return toResponse(libro);
    }

    public List<LibroResponse> buscarPorTituloOAutor(String termino) {
        return libroRepository.buscarPorTituloOAutor(termino).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<LibroResponse> buscarDisponiblesPorCategoria(String categoria) {
        return libroRepository.buscarDisponiblesPorCategoria(categoria).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LibroResponse registrar(LibroRequest request) {
        if (libroRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("Ya existe un libro registrado con el ISBN: " + request.isbn());
        }

        Libro libro = new Libro();
        libro.setIsbn(request.isbn());
        libro.setTitulo(request.titulo());
        libro.setAutor(request.autor());
        libro.setEditorial(request.editorial());
        libro.setAnioPublicacion(request.anioPublicacion());
        libro.setCategoria(request.categoria());
        libro.setStockTotal(request.stockTotal());
        libro.setStockDisponible(request.stockTotal());
        libro.setActivo(true);

        return toResponse(libroRepository.save(libro));
    }

    @Transactional
    public LibroResponse actualizar(Long id, LibroRequest request) {
        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Libro no encontrado con ID: " + id));

        if (!libro.getIsbn().equals(request.isbn()) && libroRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("Ya existe otro libro con el ISBN: " + request.isbn());
        }

        int prestadosActualmente = libro.getStockTotal() - libro.getStockDisponible();
        if (request.stockTotal() < prestadosActualmente) {
            throw new BusinessRuleException(
                    "El stock total no puede ser menor que los ejemplares actualmente prestados (" + prestadosActualmente + ")");
        }

        libro.setIsbn(request.isbn());
        libro.setTitulo(request.titulo());
        libro.setAutor(request.autor());
        libro.setEditorial(request.editorial());
        libro.setAnioPublicacion(request.anioPublicacion());
        libro.setCategoria(request.categoria());
        libro.setStockTotal(request.stockTotal());
        libro.setStockDisponible(request.stockTotal() - prestadosActualmente);

        return toResponse(libroRepository.save(libro));
    }

    @Transactional
    public void eliminarLogico(Long id) {
        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Libro no encontrado con ID: " + id));
        libro.setActivo(false);
        libroRepository.save(libro);
    }

    private LibroResponse toResponse(Libro l) {
        return new LibroResponse(
                l.getId(),
                l.getIsbn(),
                l.getTitulo(),
                l.getAutor(),
                l.getEditorial(),
                l.getAnioPublicacion(),
                l.getCategoria(),
                l.getStockTotal(),
                l.getStockDisponible(),
                l.getActivo(),
                l.getFechaCreacion()
        );
    }
}
