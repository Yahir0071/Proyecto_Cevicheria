package pe.edu.utp.Cevicheria_GP.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Usuario;
import pe.edu.utp.Cevicheria_GP.repository.UsuarioRepository;

/**
 * CUS-01: Autenticar Usuario.
 */
@Service
@RequiredArgsConstructor
public class AccesoService {

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Transactional(readOnly = true)
    public Usuario autenticar(String nombreUsuario, String clavePlana) {
        if (nombreUsuario == null || nombreUsuario.isBlank() || clavePlana == null || clavePlana.isBlank()) {
            throw new ReglaNegocioException("Debe ingresar usuario y contraseña.");
        }

        Usuario usuario = usuarioRepository.findByNombreUsuarioAndActivoTrue(nombreUsuario.trim())
                .orElseThrow(() -> new ReglaNegocioException("Credenciales inválidas o usuario inactivo."));

        if (!passwordEncoder.matches(clavePlana, usuario.getClaveHash())) {
            throw new ReglaNegocioException("Credenciales inválidas o usuario inactivo.");
        }

        return usuario;
    }

    public String codificarClave(String clavePlana) {
        return passwordEncoder.encode(clavePlana);
    }

    public String rutaInicioPorRol(String nombreRol) {
        if (nombreRol == null) {
            return "/auth/login";
        }
        return switch (nombreRol.toUpperCase()) {
            case "MESERO" -> "/salon";
            case "COCINERO" -> "/cocina";
            case "CAJERO" -> "/caja";
            case "ADMINISTRADOR" -> "/admin/carta";
            default -> "/auth/login";
        };
    }
}
