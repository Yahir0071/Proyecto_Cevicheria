package pe.edu.utp.Cevicheria_GP.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.config.SessionConstants;
import pe.edu.utp.Cevicheria_GP.dto.ProcesarPagoRequest;
import pe.edu.utp.Cevicheria_GP.dto.ResultadoPagoDTO;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Comprobante;
import pe.edu.utp.Cevicheria_GP.model.enums.MetodoPago;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoComprobante;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoDocumento;
import pe.edu.utp.Cevicheria_GP.repository.ComprobanteRepository;
import pe.edu.utp.Cevicheria_GP.service.PagoService;

/**
 * Controlador de Caja, Cobros y Comprobantes (CUS-07, CUS-08 y CUS-09).
 * Rutas: /caja/** y /pagos/**
 */
@Controller
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;
    private final ComprobanteRepository comprobanteRepository;

    @GetMapping("/caja")
    public String vistaCaja(
            @RequestParam(value = "idCuenta", required = false) Long idCuentaSeleccionada,
            Model model) {
        model.addAttribute("cuentasAbiertas", pagoService.listarCuentasAbiertas());
        model.addAttribute("metodosPago", MetodoPago.values());
        model.addAttribute("tiposComprobante", TipoComprobante.values());
        model.addAttribute("tiposDocumento", TipoDocumento.values());

        if (idCuentaSeleccionada != null) {
            try {
                model.addAttribute("resumenCuenta", pagoService.liquidarCuenta(idCuentaSeleccionada));
            } catch (ReglaNegocioException ex) {
                model.addAttribute("mensajeError", ex.getMessage());
            }
        }

        return "caja/vistaCaja";
    }

    @PostMapping("/pagos/procesar")
    public String procesarPago(
            @ModelAttribute ProcesarPagoRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long idCajero = (Long) session.getAttribute(SessionConstants.USUARIO_ID);
        try {
            ResultadoPagoDTO resultado = pagoService.procesarPago(request, idCajero);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Cobro registrado con éxito. Comprobante "
                            + resultado.getComprobante().getNumeroCompleto()
                            + (resultado.getVuelto().signum() > 0 ? " | Vuelto: S/ " + resultado.getVuelto() : ""));
            return "redirect:/pagos/comprobante/" + resultado.getComprobante().getIdComprobante();
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return request.getIdCuenta() != null
                    ? "redirect:/caja?idCuenta=" + request.getIdCuenta()
                    : "redirect:/caja";
        }
    }

    @GetMapping("/pagos/comprobante/{idComprobante}")
    public String verComprobante(@PathVariable("idComprobante") Long idComprobante, Model model) {
        Comprobante comprobante = comprobanteRepository.findById(idComprobante)
                .orElseThrow(() -> new ReglaNegocioException("El comprobante solicitado no existe."));
        model.addAttribute("comprobante", comprobante);
        model.addAttribute("resumenCuenta", pagoService.liquidarCuenta(comprobante.getCuenta().getIdCuenta()));
        return "caja/comprobante";
    }
}
