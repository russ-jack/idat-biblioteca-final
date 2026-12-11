package pe.edu.idat.biblioteca.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroRequest;
import pe.edu.idat.biblioteca.dto.LibroDto.LibroResponse;
import pe.edu.idat.biblioteca.entity.Libro;
import pe.edu.idat.biblioteca.exception.BusinessRuleException;
import pe.edu.idat.biblioteca.exception.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de las reglas de negocio del catálogo de libros.
 */
@ExtendWith(MockitoExtension.class)
class LibroServiceTest {

    @Mock
    private pe.edu.idat.biblioteca.repository.LibroRepository libroRepository;

    @InjectMocks
    private LibroService libroService;

    private LibroRequest requestValido() {
        return new LibroRequest("9780134685991", "Effective Java", "Joshua Bloch",
                "Addison-Wesley", 2018, "Programación", 4);
    }

    @Test
    @DisplayName("Registrar un libro nuevo deja el stock disponible igual al total")
    void registraLibroNuevo() {
        when(libroRepository.existsByIsbn("9780134685991")).thenReturn(false);
        when(libroRepository.save(any(Libro.class))).thenAnswer(invocacion -> {
            Libro libro = invocacion.getArgument(0);
            libro.setId(10L);
            libro.setFechaCreacion(LocalDateTime.now());
            return libro;
        });

        LibroResponse respuesta = libroService.registrar(requestValido());

        assertThat(respuesta.id()).isEqualTo(10L);
        assertThat(respuesta.stockTotal()).isEqualTo(4);
        assertThat(respuesta.stockDisponible()).isEqualTo(4);
        assertThat(respuesta.activo()).isTrue();
    }

    @Test
    @DisplayName("No se permite registrar dos libros con el mismo ISBN")
    void rechazaIsbnDuplicado() {
        when(libroRepository.existsByIsbn("9780134685991")).thenReturn(true);

        assertThatThrownBy(() -> libroService.registrar(requestValido()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ISBN");

        verify(libroRepository, never()).save(any(Libro.class));
    }

    @Test
    @DisplayName("Consultar un libro inexistente lanza ResourceNotFoundException")
    void fallaSiElLibroNoExiste() {
        when(libroRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> libroService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("No se puede reducir el stock total por debajo de los ejemplares prestados")
    void rechazaStockMenorAlPrestado() {
        Libro existente = new Libro();
        existente.setId(1L);
        existente.setIsbn("9780134685991");
        existente.setStockTotal(5);
        existente.setStockDisponible(2);
        when(libroRepository.findById(1L)).thenReturn(Optional.of(existente));

        LibroRequest reducido = new LibroRequest("9780134685991", "Effective Java", "Joshua Bloch",
                "Addison-Wesley", 2018, "Programación", 2);

        assertThatThrownBy(() -> libroService.actualizar(1L, reducido))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("prestados");
    }

    @Test
    @DisplayName("Actualizar el stock conserva los ejemplares prestados")
    void actualizaStockRespetandoPrestados() {
        Libro existente = new Libro();
        existente.setId(1L);
        existente.setIsbn("9780134685991");
        existente.setStockTotal(5);
        existente.setStockDisponible(2);
        when(libroRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(libroRepository.save(any(Libro.class))).thenAnswer(inv -> inv.getArgument(0));

        LibroRequest ampliado = new LibroRequest("9780134685991", "Effective Java", "Joshua Bloch",
                "Addison-Wesley", 2018, "Programación", 10);

        LibroResponse respuesta = libroService.actualizar(1L, ampliado);

        assertThat(respuesta.stockTotal()).isEqualTo(10);
        assertThat(respuesta.stockDisponible()).isEqualTo(7);
    }
}
