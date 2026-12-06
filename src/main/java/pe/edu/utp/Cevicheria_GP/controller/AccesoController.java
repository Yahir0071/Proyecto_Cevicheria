package pe.edu.utp.Cevicheria_GP.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.config.SessionConstants;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Usuario;
import pe.edu.utp.Cevicheria_GP.service.IAccesoService;

/**
 * Controlador de Acceso y Autenticación (CUS-01 - /auth/**).
 */
@Controller
@RequiredArgsConstructor
public class AccesoController {

    private final IAccesoService accesoService;

    @GetMapping("/")
    public String inicio(HttpSession session) {
        if (session.getAttribute(SessionConstants.USUARIO_ID) != null) {
            String rol = String.valueOf(session.getAttribute(SessionConstants.USUARIO_ROL));
            return "redirect:" + accesoService.rutaInicioPorRol(rol);
        }
        return "redirect:/auth/login";
    }

    @GetMapping("/auth/login")
    public String mostrarLogin(@RequestParam(value = "sinPermiso", required = false) Boolean sinPermiso, Model model) {
        if (Boolean.TRUE.equals(sinPermiso)) {
            model.addAttribute("mensajeError", "No tiene permisos para acceder al módulo solicitado.");
        }
        return "acceso/vistaAcceso";
    }

    @PostMapping("/auth/login")
    public String iniciarSesion(
            @RequestParam("nombreUsuario") String nombreUsuario,
            @RequestParam("clave") String clave,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = accesoService.autenticar(nombreUsuario, clave);
            session.setAttribute(SessionConstants.USUARIO_ID, usuario.getIdUsuario());
            session.setAttribute(SessionConstants.USUARIO_NOMBRE, usuario.getNombreCompleto());
            session.setAttribute(SessionConstants.USUARIO_USERNAME, usuario.getNombreUsuario());
            session.setAttribute(SessionConstants.USUARIO_ROL, usuario.getRol().getNombre());

            return "redirect:" + accesoService.rutaInicioPorRol(usuario.getRol().getNombre());
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/auth/login";
        }
    }

    @PostMapping("/auth/logout")
    public String cerrarSesion(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("mensajeExito", "Sesión cerrada correctamente.");
        return "redirect:/auth/login";
    }
}
