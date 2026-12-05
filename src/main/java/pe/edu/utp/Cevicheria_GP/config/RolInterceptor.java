package pe.edu.utp.Cevicheria_GP.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * Interceptor que valida la sesión activa y los permisos por rol según la ruta solicitada (CUS-01).
 */
@Component
public class RolInterceptor implements HandlerInterceptor {

    private static final Set<String> ROLES_SALON = Set.of("MESERO", "ADMINISTRADOR");
    private static final Set<String> ROLES_COCINA = Set.of("COCINERO", "ADMINISTRADOR");
    private static final Set<String> ROLES_CAJA = Set.of("CAJERO", "ADMINISTRADOR");
    private static final Set<String> ROLES_ADMIN = Set.of("ADMINISTRADOR");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionConstants.USUARIO_ID) == null) {
            response.sendRedirect("/auth/login");
            return false;
        }

        String rol = String.valueOf(session.getAttribute(SessionConstants.USUARIO_ROL)).toUpperCase();
        String uri = request.getRequestURI();

        boolean permitido = true;
        if (uri.startsWith("/salon") || uri.startsWith("/pedidos")) {
            permitido = ROLES_SALON.contains(rol);
        } else if (uri.startsWith("/cocina")) {
            permitido = ROLES_COCINA.contains(rol);
        } else if (uri.startsWith("/caja") || uri.startsWith("/pagos")) {
            permitido = ROLES_CAJA.contains(rol);
        } else if (uri.startsWith("/admin/carta")) {
            permitido = ROLES_ADMIN.contains(rol);
        }

        if (!permitido) {
            response.sendRedirect("/auth/login?sinPermiso=true");
            return false;
        }

        return true;
    }
}
