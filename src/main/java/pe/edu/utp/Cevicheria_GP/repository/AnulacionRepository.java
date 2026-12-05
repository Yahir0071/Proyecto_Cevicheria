package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.utp.Cevicheria_GP.model.entity.Anulacion;

import java.util.List;

public interface AnulacionRepository extends JpaRepository<Anulacion, Long> {
    List<Anulacion> findByDetallePedidoIdDetallePedido(Long idDetallePedido);
    List<Anulacion> findAllByOrderByFechaHoraDesc();

    @Query("""
            SELECT a FROM Anulacion a
            JOIN FETCH a.mesero
            JOIN FETCH a.detallePedido d
            JOIN FETCH d.plato
            JOIN FETCH d.pedido p
            JOIN FETCH p.mesa
            ORDER BY a.fechaHora DESC
            """)
    List<Anulacion> findAllConRelacionesOrderByFechaHoraDesc();
}
