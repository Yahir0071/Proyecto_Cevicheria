package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPedido;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByEstadoInOrderByFechaHoraRegistroAsc(Collection<EstadoPedido> estados);
    List<Pedido> findByMesaIdMesaAndEstadoInOrderByFechaHoraRegistroDesc(Long idMesa, Collection<EstadoPedido> estados);
    List<Pedido> findByCuentaIdCuentaOrderByFechaHoraRegistroAsc(Long idCuenta);
    Optional<Pedido> findByNumeroPedido(String numeroPedido);

    @Query("SELECT MAX(p.idPedido) FROM Pedido p")
    Long obtenerUltimoIdPedido();
}
