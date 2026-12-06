package pe.edu.utp.Cevicheria_GP.service;

import pe.edu.utp.Cevicheria_GP.model.entity.Categoria;
import pe.edu.utp.Cevicheria_GP.model.entity.Plato;

import java.math.BigDecimal;
import java.util.List;

/**
 * Interfaz del servicio de Mantenimiento de Carta y Categorías (CUS-10).
 */
public interface ICartaService {

    List<Categoria> listarCategoriasActivas();

    List<Categoria> listarTodasLasCategorias();

    Categoria guardarCategoria(Long idCategoria, String nombre, String descripcion, boolean activo);

    Categoria cambiarEstadoCategoria(Long idCategoria, boolean activo);

    List<Plato> listarTodosLosPlatos();

    List<Plato> listarPlatosActivos();

    Plato guardarPlato(Long idPlato, Long idCategoria, String nombre, String descripcion,
                       BigDecimal precioActual, String imagenUrl, boolean disponible, boolean activo);

    Plato cambiarDisponibilidad(Long idPlato, boolean disponible);

    Plato cambiarEstadoActivo(Long idPlato, boolean activo);
}
