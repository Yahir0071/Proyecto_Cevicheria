package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Mesa;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoMesa;

import java.util.List;
import java.util.Optional;

public interface MesaRepository extends JpaRepository<Mesa, Long> {
    List<Mesa> findAllByOrderByNumeroAsc();
    Optional<Mesa> findByNumero(Integer numero);
    List<Mesa> findByEstadoOrderByNumeroAsc(EstadoMesa estado);
}
