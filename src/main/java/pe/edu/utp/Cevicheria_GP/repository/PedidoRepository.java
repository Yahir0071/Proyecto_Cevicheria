package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.mesa
            JOIN FETCH p.mesero
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.plato
            WHERE p.estado IN :estados
            ORDER BY p.fechaHoraRegistro ASC
            """)
    List<Pedido> findByEstadoInConDetalles(@Param("estados") Collection<EstadoPedido> estados);

    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.mesa
            JOIN FETCH p.mesero
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.plato
            WHERE p.mesa.idMesa = :idMesa AND p.estado IN :estados
            ORDER BY p.fechaHoraRegistro DESC
            """)
    List<Pedido> findByMesaYEstadosConDetalles(
            @Param("idMesa") Long idMesa,
            @Param("estados") Collection<EstadoPedido> estados);
}
