package pe.edu.idat.biblioteca.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.idat.biblioteca.dto.UsuarioDto.ActualizarRolesRequest;
import pe.edu.idat.biblioteca.dto.UsuarioDto.UsuarioResponse;
import pe.edu.idat.biblioteca.entity.Rol;
import pe.edu.idat.biblioteca.entity.Usuario;
import pe.edu.idat.biblioteca.exception.ResourceNotFoundException;
import pe.edu.idat.biblioteca.repository.RolRepository;
import pe.edu.idat.biblioteca.repository.UsuarioRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Servicio de administración de cuentas de usuario y asignación de roles.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        return toResponse(usuario);
    }

    public List<UsuarioResponse> buscarPorRol(String nombreRol) {
        return usuarioRepository.buscarPorRol(nombreRol).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<UsuarioResponse> buscarPorNombreOCodigo(String texto) {
        return usuarioRepository.buscarPorNombreOCodigo(texto).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponse actualizarRoles(Long id, ActualizarRolesRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        Set<Rol> nuevosRoles = new HashSet<>();
        for (String nombreRol : request.roles()) {
            Rol rol = rolRepository.findByNombre(nombreRol)
                    .orElseThrow(() -> new ResourceNotFoundException("Rol no encontrado: " + nombreRol));
            nuevosRoles.add(rol);
        }

        usuario.setRoles(nuevosRoles);
        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, boolean activo) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        usuario.setActivo(activo);
        return toResponse(usuarioRepository.save(usuario));
    }

    private UsuarioResponse toResponse(Usuario u) {
        Set<String> roles = u.getRoles().stream()
                .map(Rol::getNombre)
                .collect(Collectors.toSet());
        return new UsuarioResponse(
                u.getId(),
                u.getCodigoUniversitario(),
                u.getNombres(),
                u.getApellidos(),
                u.getEmail(),
                u.getActivo(),
                u.getFechaRegistro(),
                roles
        );
    }
}
