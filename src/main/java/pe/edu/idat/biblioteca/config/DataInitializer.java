package pe.edu.idat.biblioteca.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pe.edu.idat.biblioteca.entity.Libro;
import pe.edu.idat.biblioteca.entity.Rol;
import pe.edu.idat.biblioteca.entity.Usuario;
import pe.edu.idat.biblioteca.repository.LibroRepository;
import pe.edu.idat.biblioteca.repository.RolRepository;
import pe.edu.idat.biblioteca.repository.UsuarioRepository;

import java.util.Set;

/**
 * Inicializador de datos base en MySQL (roles, usuarios de prueba y catálogo inicial).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RolRepository rolRepository,
                           UsuarioRepository usuarioRepository,
                           LibroRepository libroRepository,
                           PasswordEncoder passwordEncoder) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Rol rolAdmin = rolRepository.findByNombre("ROLE_ADMIN")
                .orElseGet(() -> rolRepository.save(new Rol(
                        "ROLE_ADMIN",
                        "Administrador de biblioteca con control total sobre catálogo, préstamos y usuarios"
                )));

        Rol rolUsuario = rolRepository.findByNombre("ROLE_USUARIO")
                .orElseGet(() -> rolRepository.save(new Rol(
                        "ROLE_USUARIO",
                        "Estudiante o docente universitario que consulta catálogo y su historial de préstamos"
                )));

        if (!usuarioRepository.existsByEmail("admin@idat.edu.pe")) {
            Usuario admin = new Usuario();
            admin.setCodigoUniversitario("ADM0001");
            admin.setNombres("Carlos");
            admin.setApellidos("Mendoza Quispe");
            admin.setEmail("admin@idat.edu.pe");
            admin.setPassword(passwordEncoder.encode("Admin123!"));
            admin.setActivo(true);
            admin.setRoles(Set.of(rolAdmin));
            usuarioRepository.save(admin);
        }

        if (!usuarioRepository.existsByEmail("usuario@idat.edu.pe")) {
            Usuario estudiante = new Usuario();
            estudiante.setCodigoUniversitario("EST202601");
            estudiante.setNombres("Lucia");
            estudiante.setApellidos("Torres Paredes");
            estudiante.setEmail("usuario@idat.edu.pe");
            estudiante.setPassword(passwordEncoder.encode("Usuario123!"));
            estudiante.setActivo(true);
            estudiante.setRoles(Set.of(rolUsuario));
            usuarioRepository.save(estudiante);
        }

        if (libroRepository.count() == 0) {
            Libro l1 = new Libro();
            l1.setIsbn("9780132350884");
            l1.setTitulo("Clean Code: A Handbook of Agile Software Craftsmanship");
            l1.setAutor("Robert C. Martin");
            l1.setEditorial("Prentice Hall");
            l1.setAnioPublicacion(2008);
            l1.setCategoria("Ingeniería de Software");
            l1.setStockTotal(5);
            l1.setStockDisponible(5);
            libroRepository.save(l1);

            Libro l2 = new Libro();
            l2.setIsbn("9780134685991");
            l2.setTitulo("Effective Java");
            l2.setAutor("Joshua Bloch");
            l2.setEditorial("Addison-Wesley");
            l2.setAnioPublicacion(2018);
            l2.setCategoria("Programación Java");
            l2.setStockTotal(4);
            l2.setStockDisponible(4);
            libroRepository.save(l2);

            Libro l3 = new Libro();
            l3.setIsbn("9781617294945");
            l3.setTitulo("Spring in Action");
            l3.setAutor("Craig Walls");
            l3.setEditorial("Manning Publications");
            l3.setAnioPublicacion(2022);
            l3.setCategoria("Frameworks Backend");
            l3.setStockTotal(3);
            l3.setStockDisponible(3);
            libroRepository.save(l3);
        }
    }
}
