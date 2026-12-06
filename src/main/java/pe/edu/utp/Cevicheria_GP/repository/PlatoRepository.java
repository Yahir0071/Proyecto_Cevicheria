package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Plato;

import java.util.List;

public interface PlatoRepository extends JpaRepository<Plato, Long> {
    List<Plato> findByActivoTrueOrderByCategoriaIdCategoriaAscNombreAsc();
    List<Plato> findByActivoTrueAndCategoriaActivoTrueOrderByCategoriaIdCategoriaAscNombreAsc();
    List<Plato> findByCategoriaIdCategoriaAndActivoTrueOrderByNombreAsc(Long idCategoria);
    List<Plato> findByActivoTrueAndDisponibleTrueOrderByNombreAsc();
}
