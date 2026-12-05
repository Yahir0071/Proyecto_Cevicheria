package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Anulacion;

import java.util.List;

public interface AnulacionRepository extends JpaRepository<Anulacion, Long> {
    List<Anulacion> findByDetallePedidoIdDetallePedido(Long idDetallePedido);
    List<Anulacion> findAllByOrderByFechaHoraDesc();
}
