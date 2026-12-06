package pe.edu.utp.Cevicheria_GP.exception;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.config.SessionConstants;
import pe.edu.utp.Cevicheria_GP.service.IAccesoService;

/**
 * Manejo centralizado de excepciones de negocio para evitar páginas 500 crudas en la interfaz web.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final IAccesoService accesoService;

    @ExceptionHandler(ReglaNegocioException.class)
    public String manejarReglaNegocio(
            ReglaNegocioException ex,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        Object rol = session.getAttribute(SessionConstants.USUARIO_ROL);
        if (rol != null) {
            return "redirect:" + accesoService.rutaInicioPorRol(String.valueOf(rol));
        }
        return "redirect:/auth/login";
    }
}
