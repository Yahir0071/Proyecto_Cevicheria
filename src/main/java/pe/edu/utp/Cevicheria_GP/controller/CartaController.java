package pe.edu.utp.Cevicheria_GP.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Plato;
import pe.edu.utp.Cevicheria_GP.service.CartaService;

import java.math.BigDecimal;

/**
 * Controlador de Mantenimiento de Carta (CUS-10 - /admin/carta/**).
 */
@Controller
@RequestMapping("/admin/carta")
@RequiredArgsConstructor
public class CartaController {

    private final CartaService cartaService;

    @GetMapping
    public String vistaCarta(Model model) {
        model.addAttribute("categorias", cartaService.listarCategoriasActivas());
        model.addAttribute("platos", cartaService.listarTodosLosPlatos());
        return "carta/vistaCarta";
    }

    @PostMapping("/platos/guardar")
    public String guardarPlato(
            @RequestParam(value = "idPlato", required = false) Long idPlato,
            @RequestParam("idCategoria") Long idCategoria,
            @RequestParam("nombre") String nombre,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam("precioActual") BigDecimal precioActual,
            @RequestParam(value = "imagenUrl", required = false) String imagenUrl,
            @RequestParam(value = "disponible", defaultValue = "true") boolean disponible,
            @RequestParam(value = "activo", defaultValue = "true") boolean activo,
            RedirectAttributes redirectAttributes) {
        try {
            Plato guardado = cartaService.guardarPlato(
                    idPlato, idCategoria, nombre, descripcion, precioActual, imagenUrl, disponible, activo);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Plato '" + guardado.getNombre() + "' guardado correctamente.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/carta";
    }

    @PostMapping("/platos/{idPlato}/disponibilidad")
    public String cambiarDisponibilidad(
            @PathVariable("idPlato") Long idPlato,
            @RequestParam("disponible") boolean disponible,
            RedirectAttributes redirectAttributes) {
        try {
            Plato p = cartaService.cambiarDisponibilidad(idPlato, disponible);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Disponibilidad de '" + p.getNombre() + "' actualizada a " + (disponible ? "DISPONIBLE" : "AGOTADO") + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/carta";
    }

    @PostMapping("/platos/{idPlato}/activo")
    public String cambiarEstadoActivo(
            @PathVariable("idPlato") Long idPlato,
            @RequestParam("activo") boolean activo,
            RedirectAttributes redirectAttributes) {
        try {
            Plato p = cartaService.cambiarEstadoActivo(idPlato, activo);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Plato '" + p.getNombre() + "' " + (activo ? "activado" : "desactivado") + " en la carta.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/carta";
    }
}
