package pe.edu.idat.biblioteca.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pe.edu.idat.biblioteca.entity.Libro;

import java.util.List;
import java.util.Optional;

@Repository
public interface LibroRepository extends JpaRepository<Libro, Long> {

    Optional<Libro> findByIsbn(String isbn);

    boolean existsByIsbn(String isbn);

    List<Libro> findByActivoTrue();

    /**
     * Método @Query #3 (Alumno 2): Búsqueda de libros activos por título o autor (insensible a mayúsculas).
     */
    @Query("SELECT l FROM Libro l WHERE l.activo = true AND " +
           "(LOWER(l.titulo) LIKE LOWER(CONCAT('%', :termino, '%')) " +
           "OR LOWER(l.autor) LIKE LOWER(CONCAT('%', :termino, '%')))")
    List<Libro> buscarPorTituloOAutor(@Param("termino") String termino);

    /**
     * Método @Query #4 (Alumno 2): Lista libros disponibles (stockDisponible > 0) de una categoría específica.
     */
    @Query("SELECT l FROM Libro l WHERE l.activo = true AND l.stockDisponible > 0 " +
           "AND LOWER(l.categoria) = LOWER(:categoria) ORDER BY l.titulo ASC")
    List<Libro> buscarDisponiblesPorCategoria(@Param("categoria") String categoria);
}
