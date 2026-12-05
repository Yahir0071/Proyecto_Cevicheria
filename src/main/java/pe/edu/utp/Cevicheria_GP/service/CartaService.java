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
 * CUS-10: Gestionar Carta de Platos y Categorías (Tarjetas CRC 3.7.5, 3.7.7 y 3.7.8).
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
    public List<Categoria> listarTodasLasCategorias() {
        return categoriaRepository.findAll();
    }

    @Transactional
    public Categoria guardarCategoria(Long idCategoria, String nombre, String descripcion, boolean activo) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre de la categoría es obligatorio.");
        }
        String nombreLimpio = nombre.trim();

        categoriaRepository.findByNombreIgnoreCase(nombreLimpio).ifPresent(existente -> {
            if (idCategoria == null || !existente.getIdCategoria().equals(idCategoria)) {
                throw new ReglaNegocioException("Ya existe una categoría con el nombre '" + nombreLimpio + "'.");
            }
        });

        Categoria categoria = idCategoria != null
                ? categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ReglaNegocioException("La categoría a editar no existe."))
                : new Categoria();

        categoria.setNombre(nombreLimpio);
        categoria.setDescripcion(descripcion);
        categoria.setActivo(activo);
        return categoriaRepository.save(categoria);
    }

    @Transactional
    public Categoria cambiarEstadoCategoria(Long idCategoria, boolean activo) {
        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ReglaNegocioException("La categoría no existe."));
        categoria.setActivo(activo);
        return categoriaRepository.save(categoria);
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
        if (precioActual.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ReglaNegocioException("El precio del plato no puede superar S/ 99999999.99.");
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
