package pe.edu.idat.biblioteca.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.idat.biblioteca.dto.PrestamoDto.DevolucionRequest;
import pe.edu.idat.biblioteca.dto.PrestamoDto.PrestamoRequest;
import pe.edu.idat.biblioteca.dto.PrestamoDto.PrestamoResponse;
import pe.edu.idat.biblioteca.entity.EstadoPrestamo;
import pe.edu.idat.biblioteca.entity.Libro;
import pe.edu.idat.biblioteca.entity.Prestamo;
import pe.edu.idat.biblioteca.entity.Usuario;
import pe.edu.idat.biblioteca.exception.BusinessRuleException;
import pe.edu.idat.biblioteca.exception.ResourceNotFoundException;
import pe.edu.idat.biblioteca.repository.LibroRepository;
import pe.edu.idat.biblioteca.repository.PrestamoRepository;
import pe.edu.idat.biblioteca.repository.UsuarioRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Servicio de gestión de préstamos y devoluciones con control transaccional (@Transactional).
 */
@Service
public class PrestamoService {

    private static final int MAX_PRESTAMOS_ACTIVOS_POR_USUARIO = 3;

    private final PrestamoRepository prestamoRepository;
    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;

    public PrestamoService(PrestamoRepository prestamoRepository,
                           UsuarioRepository usuarioRepository,
                           LibroRepository libroRepository) {
        this.prestamoRepository = prestamoRepository;
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
    }

    public List<PrestamoResponse> listarTodos() {
        return prestamoRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<PrestamoResponse> listarHistorialPorEmail(String email) {
        return prestamoRepository.listarHistorialPorEmailUsuario(email).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<PrestamoResponse> listarVencidos() {
        return prestamoRepository.buscarPrestamosVencidos(LocalDate.now()).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * TRANSACCIÓN ATÓMICA #1: Registra un préstamo validando usuario activo,
     * límite de préstamos simultáneos y disponibilidad de stock, descontando 1 unidad del libro.
     * Si ocurre cualquier excepción, Spring revierte todos los cambios automáticamente.
     */
    @Transactional(rollbackFor = Exception.class)
    public PrestamoResponse registrarPrestamo(PrestamoRequest request) {
        Usuario usuario = usuarioRepository.findById(request.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + request.usuarioId()));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new BusinessRuleException("El usuario se encuentra inactivo y no puede solicitar préstamos");
        }

        long activos = prestamoRepository.countByUsuarioIdAndEstado(usuario.getId(), EstadoPrestamo.ACTIVO);
        if (activos >= MAX_PRESTAMOS_ACTIVOS_POR_USUARIO) {
            throw new BusinessRuleException("El usuario ya alcanzó el límite de " + MAX_PRESTAMOS_ACTIVOS_POR_USUARIO + " préstamos activos");
        }

        Libro libro = libroRepository.findById(request.libroId())
                .orElseThrow(() -> new ResourceNotFoundException("Libro no encontrado con ID: " + request.libroId()));

        if (!Boolean.TRUE.equals(libro.getActivo())) {
            throw new BusinessRuleException("El libro seleccionado no se encuentra activo en el catálogo");
        }

        if (libro.getStockDisponible() <= 0) {
            throw new BusinessRuleException("No hay ejemplares disponibles para el libro: " + libro.getTitulo());
        }

        // Descuento de stock + registro del préstamo dentro de la misma transacción
        libro.setStockDisponible(libro.getStockDisponible() - 1);
        libroRepository.save(libro);

        Prestamo prestamo = new Prestamo();
        prestamo.setUsuario(usuario);
        prestamo.setLibro(libro);
        prestamo.setFechaPrestamo(LocalDate.now());
        prestamo.setFechaDevolucionEsperada(request.fechaDevolucionEsperada());
        prestamo.setEstado(EstadoPrestamo.ACTIVO);
        prestamo.setObservaciones(request.observaciones());

        return toResponse(prestamoRepository.save(prestamo));
    }

    /**
     * TRANSACCIÓN ATÓMICA #2: Registra la devolución de un libro y repone el stock disponible.
     */
    @Transactional(rollbackFor = Exception.class)
    public PrestamoResponse registrarDevolucion(Long prestamoId, DevolucionRequest request) {
        Prestamo prestamo = prestamoRepository.findById(prestamoId)
                .orElseThrow(() -> new ResourceNotFoundException("Préstamo no encontrado con ID: " + prestamoId));

        if (prestamo.getEstado() == EstadoPrestamo.DEVUELTO) {
            throw new BusinessRuleException("Este préstamo ya fue devuelto anteriormente");
        }

        Libro libro = prestamo.getLibro();
        libro.setStockDisponible(libro.getStockDisponible() + 1);
        libroRepository.save(libro);

        prestamo.setEstado(EstadoPrestamo.DEVUELTO);
        prestamo.setFechaDevolucionReal(LocalDate.now());
        if (request != null && request.observaciones() != null && !request.observaciones().isBlank()) {
            prestamo.setObservaciones(request.observaciones());
        }

        return toResponse(prestamoRepository.save(prestamo));
    }

    private PrestamoResponse toResponse(Prestamo p) {
        return new PrestamoResponse(
                p.getId(),
                p.getUsuario().getId(),
                p.getUsuario().getNombres() + " " + p.getUsuario().getApellidos(),
                p.getUsuario().getEmail(),
                p.getLibro().getId(),
                p.getLibro().getTitulo(),
                p.getLibro().getIsbn(),
                p.getFechaPrestamo(),
                p.getFechaDevolucionEsperada(),
                p.getFechaDevolucionReal(),
                p.getEstado(),
                p.getObservaciones()
        );
    }
}
