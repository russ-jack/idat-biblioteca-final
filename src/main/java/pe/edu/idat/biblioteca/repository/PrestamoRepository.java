package pe.edu.idat.biblioteca.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pe.edu.idat.biblioteca.entity.EstadoPrestamo;
import pe.edu.idat.biblioteca.entity.Prestamo;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    List<Prestamo> findByUsuarioId(Long usuarioId);

    long countByUsuarioIdAndEstado(Long usuarioId, EstadoPrestamo estado);

    /**
     * Método @Query #5 (Alumno 3): Obtiene el historial completo de préstamos de un usuario por su correo.
     */
    @Query("SELECT p FROM Prestamo p JOIN FETCH p.libro JOIN FETCH p.usuario " +
           "WHERE p.usuario.email = :email ORDER BY p.fechaPrestamo DESC")
    List<Prestamo> listarHistorialPorEmailUsuario(@Param("email") String email);

    /**
     * Método @Query #6 (Alumno 3): Detecta préstamos activos cuya fecha de devolución esperada ya venció.
     */
    @Query("SELECT p FROM Prestamo p JOIN FETCH p.libro JOIN FETCH p.usuario " +
           "WHERE p.estado = 'ACTIVO' AND p.fechaDevolucionEsperada < :fechaActual")
    List<Prestamo> buscarPrestamosVencidos(@Param("fechaActual") LocalDate fechaActual);
}
