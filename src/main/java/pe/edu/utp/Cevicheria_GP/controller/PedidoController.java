package pe.edu.utp.Cevicheria_GP.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.config.SessionConstants;
import pe.edu.utp.Cevicheria_GP.dto.RegistrarPedidoRequest;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;
import pe.edu.utp.Cevicheria_GP.service.ICartaService;
import pe.edu.utp.Cevicheria_GP.service.IPedidoService;

/**
 * Controlador de Salón y Pedidos (CUS-02, CUS-03, CUS-04, CUS-05 y CUS-11).
 * Rutas: /salon/** y /pedidos/**
 */
@Controller
@RequiredArgsConstructor
public class PedidoController {

    private final IPedidoService pedidoService;
    private final ICartaService cartaService;

    @GetMapping("/salon")
    public String vistaSalon(
            @RequestParam(value = "idMesa", required = false) Long idMesaSeleccionada,
            Model model) {
        model.addAttribute("mesas", pedidoService.listarMesas());
        model.addAttribute("categorias", cartaService.listarCategoriasActivas());
        model.addAttribute("platos", cartaService.listarPlatosActivos());
        model.addAttribute("idMesaSeleccionada", idMesaSeleccionada);

        if (idMesaSeleccionada != null) {
            model.addAttribute("pedidosActivos", pedidoService.listarPedidosActivosDeMesa(idMesaSeleccionada));
        }

        return "salon/vistaSalon";
    }

    @PostMapping("/salon/mesa/{idMesa}/abrir")
    public String abrirMesa(@PathVariable("idMesa") Long idMesa, RedirectAttributes redirectAttributes) {
        try {
            pedidoService.abrirMesa(idMesa);
            redirectAttributes.addFlashAttribute("mensajeExito", "Mesa ocupada y cuenta abierta.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/salon?idMesa=" + idMesa;
    }

    /**
     * Excepción E2 de CUS-03: liberar mesa ocupada cuando se cancela el registro sin pedidos activos.
     */
    @PostMapping("/salon/mesa/{idMesa}/liberar")
    public String liberarMesa(@PathVariable("idMesa") Long idMesa, RedirectAttributes redirectAttributes) {
        try {
            pedidoService.liberarMesaSiVacia(idMesa);
            redirectAttributes.addFlashAttribute("mensajeExito", "Mesa liberada y restablecida a Disponible.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/salon?idMesa=" + idMesa;
        }
        return "redirect:/salon";
    }

    @PostMapping("/pedidos/registrar")
    public String registrarComanda(
            @ModelAttribute RegistrarPedidoRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long idMesero = (Long) session.getAttribute(SessionConstants.USUARIO_ID);
        try {
            Pedido pedido = pedidoService.registrarComanda(request, idMesero);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Comanda " + pedido.getNumeroPedido() + " enviada exitosamente a cocina.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return request.getIdMesa() != null ? "redirect:/salon?idMesa=" + request.getIdMesa() : "redirect:/salon";
    }

    @PostMapping("/pedidos/{idPedido}/por-cobrar")
    public String marcarPedidoPorCobrar(
            @PathVariable("idPedido") Long idPedido,
            @RequestParam(value = "idMesa", required = false) Long idMesa,
            RedirectAttributes redirectAttributes) {
        try {
            Pedido pedido = pedidoService.marcarPorCobrar(idPedido);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Pedido " + pedido.getNumeroPedido() + " enviado a caja (POR COBRAR).");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return idMesa != null ? "redirect:/salon?idMesa=" + idMesa : "redirect:/salon";
    }

    @PostMapping("/pedidos/{idPedido}/anular")
    public String anularPedidoTotal(
            @PathVariable("idPedido") Long idPedido,
            @RequestParam(value = "motivo", required = false) String motivo,
            @RequestParam(value = "motivoTipo", required = false) String motivoTipo,
            @RequestParam(value = "justificacion", required = false) String justificacion,
            @RequestParam(value = "idMesa", required = false) Long idMesa,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long idMesero = (Long) session.getAttribute(SessionConstants.USUARIO_ID);
        try {
            String motivoFinal = construirMotivoAnulacion(motivo, motivoTipo, justificacion);
            Pedido anulado = pedidoService.anularPedidoTotal(idPedido, motivoFinal, idMesero);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Comanda " + anulado.getNumeroPedido() + " anulada sin cargo económico.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return idMesa != null ? "redirect:/salon?idMesa=" + idMesa : "redirect:/salon";
    }

    @PostMapping("/pedidos/detalle/{idDetalle}/anular")
    public String anularDetalleParcial(
            @PathVariable("idDetalle") Long idDetalle,
            @RequestParam("cantidad") int cantidad,
            @RequestParam(value = "motivo", required = false) String motivo,
            @RequestParam(value = "motivoTipo", required = false) String motivoTipo,
            @RequestParam(value = "justificacion", required = false) String justificacion,
            @RequestParam(value = "idMesa", required = false) Long idMesa,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long idMesero = (Long) session.getAttribute(SessionConstants.USUARIO_ID);
        try {
            String motivoFinal = construirMotivoAnulacion(motivo, motivoTipo, justificacion);
            pedidoService.anularDetalleParcial(idDetalle, cantidad, motivoFinal, idMesero);
            redirectAttributes.addFlashAttribute("mensajeExito", "Anulación parcial registrada correctamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return idMesa != null ? "redirect:/salon?idMesa=" + idMesa : "redirect:/salon";
    }

    /**
     * Soporta tanto el campo único 'motivo' como los dos campos del modal CUS-11 ('motivoTipo' + 'justificacion').
     */
    private String construirMotivoAnulacion(String motivo, String motivoTipo, String justificacion) {
        boolean tieneTipo = motivoTipo != null && !motivoTipo.isBlank();
        boolean tieneJust = justificacion != null && !justificacion.isBlank();
        if (tieneTipo && tieneJust) {
            return motivoTipo.trim() + ": " + justificacion.trim();
        }
        if (tieneTipo && !tieneJust) {
            throw new ReglaNegocioException("Debe ingresar una justificación obligatoria para la anulación.");
        }
        return motivo;
    }
}
