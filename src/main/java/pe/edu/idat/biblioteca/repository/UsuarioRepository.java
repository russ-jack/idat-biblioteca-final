package pe.edu.idat.biblioteca.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pe.edu.idat.biblioteca.entity.Usuario;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByCodigoUniversitario(String codigoUniversitario);

    boolean existsByEmail(String email);

    boolean existsByCodigoUniversitario(String codigoUniversitario);

    /**
     * Método @Query #1 (Alumno 1): Lista usuarios activos filtrados por el nombre de su rol.
     */
    @Query("SELECT u FROM Usuario u JOIN u.roles r WHERE r.nombre = :nombreRol AND u.activo = true")
    List<Usuario> buscarPorRol(@Param("nombreRol") String nombreRol);

    /**
     * Método @Query #2 (Alumno 1): Busca usuarios por coincidencia en nombres, apellidos o código universitario.
     */
    @Query("SELECT u FROM Usuario u WHERE LOWER(u.nombres) LIKE LOWER(CONCAT('%', :texto, '%')) " +
           "OR LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :texto, '%')) " +
           "OR LOWER(u.codigoUniversitario) LIKE LOWER(CONCAT('%', :texto, '%'))")
    List<Usuario> buscarPorNombreOCodigo(@Param("texto") String texto);
}
