package pe.edu.utp.Cevicheria_GP.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Categoria;
import pe.edu.utp.Cevicheria_GP.model.entity.Plato;
import pe.edu.utp.Cevicheria_GP.repository.CategoriaRepository;
import pe.edu.utp.Cevicheria_GP.repository.PlatoRepository;

import java.math.BigDecimal;
import java.util.List;

/**
 * CUS-10: Gestionar Carta de Platos y Categorías.
 */
@Service
@RequiredArgsConstructor
public class CartaService {

    private final CategoriaRepository categoriaRepository;
    private final PlatoRepository platoRepository;

    @Transactional(readOnly = true)
    public List<Categoria> listarCategoriasActivas() {
        return categoriaRepository.findByActivoTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Plato> listarTodosLosPlatos() {
        return platoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Plato> listarPlatosActivos() {
        return platoRepository.findByActivoTrueOrderByCategoriaIdCategoriaAscNombreAsc();
    }

    @Transactional
    public Plato guardarPlato(Long idPlato, Long idCategoria, String nombre, String descripcion,
                              BigDecimal precioActual, String imagenUrl, boolean disponible, boolean activo) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre del plato es obligatorio.");
        }
        if (precioActual == null || precioActual.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("El precio del plato debe ser mayor o igual a cero.");
        }

        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ReglaNegocioException("La categoría seleccionada no existe."));

        Plato plato = idPlato != null
                ? platoRepository.findById(idPlato)
                .orElseThrow(() -> new ReglaNegocioException("El plato a editar no existe."))
                : new Plato();

        plato.setCategoria(categoria);
        plato.setNombre(nombre.trim());
        plato.setDescripcion(descripcion);
        plato.setPrecioActual(precioActual);
        plato.setImagenUrl(imagenUrl);
        plato.setDisponible(disponible);
        plato.setActivo(activo);

        return platoRepository.save(plato);
    }

    @Transactional
    public Plato cambiarDisponibilidad(Long idPlato, boolean disponible) {
        Plato plato = platoRepository.findById(idPlato)
                .orElseThrow(() -> new ReglaNegocioException("El plato no existe."));
        plato.setDisponible(disponible);
        return platoRepository.save(plato);
    }

    @Transactional
    public Plato cambiarEstadoActivo(Long idPlato, boolean activo) {
        Plato plato = platoRepository.findById(idPlato)
                .orElseThrow(() -> new ReglaNegocioException("El plato no existe."));
        plato.setActivo(activo);
        return platoRepository.save(plato);
    }
}
