package pe.edu.utp.Cevicheria_GP.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;
import pe.edu.utp.Cevicheria_GP.model.entity.Plato;
import pe.edu.utp.Cevicheria_GP.service.ICartaService;
import pe.edu.utp.Cevicheria_GP.service.ICocinaService;

/**
 * Controlador de Monitor de Cocina (CUS-06 + CRC 3.7.3 disponibilidad de platos - /cocina/**).
 */
@Controller
@RequestMapping("/cocina")
@RequiredArgsConstructor
public class CocinaController {

    private final ICocinaService cocinaService;
    private final ICartaService cartaService;

    @GetMapping
    public String vistaCocina(Model model) {
        model.addAttribute("comandas", cocinaService.listarComandasActivas());
        model.addAttribute("comandasListas", cocinaService.listarComandasListas());
        model.addAttribute("anulaciones", cocinaService.listarAnulacionesRecientes());
        model.addAttribute("platos", cartaService.listarPlatosActivos());
        return "cocina/vistaCocina";
    }

    @PostMapping("/comandas/{idPedido}/iniciar")
    public String iniciarPreparacion(@PathVariable("idPedido") Long idPedido, RedirectAttributes redirectAttributes) {
        try {
            Pedido p = cocinaService.iniciarPreparacion(idPedido);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Comanda " + p.getNumeroPedido() + " marcada EN PREPARACIÓN.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cocina";
    }

    @PostMapping("/comandas/{idPedido}/listo")
    public String marcarListoParaServir(@PathVariable("idPedido") Long idPedido, RedirectAttributes redirectAttributes) {
        try {
            Pedido p = cocinaService.marcarListoParaServir(idPedido);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Comanda " + p.getNumeroPedido() + " marcada LISTO PARA SERVIR.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cocina";
    }

    @PostMapping("/comandas/{idPedido}/por-cobrar")
    public String marcarPorCobrar(@PathVariable("idPedido") Long idPedido, RedirectAttributes redirectAttributes) {
        try {
            Pedido p = cocinaService.marcarPorCobrar(idPedido);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Comanda " + p.getNumeroPedido() + " pasada a POR COBRAR.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cocina";
    }

    /**
     * Tarjeta CRC 3.7.3 (Cocinero): actualizar disponibilidad de platos desde cocina.
     */
    @PostMapping("/platos/{idPlato}/disponibilidad")
    public String actualizarDisponibilidadDesdeCocina(
            @PathVariable("idPlato") Long idPlato,
            @RequestParam("disponible") boolean disponible,
            RedirectAttributes redirectAttributes) {
        try {
            Plato plato = cartaService.cambiarDisponibilidad(idPlato, disponible);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Plato '" + plato.getNombre() + "' marcado como " + (disponible ? "DISPONIBLE" : "AGOTADO") + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cocina";
    }
}
