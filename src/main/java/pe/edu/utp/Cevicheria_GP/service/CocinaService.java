package pe.edu.utp.Cevicheria_GP.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.Anulacion;
import pe.edu.utp.Cevicheria_GP.model.entity.DetallePedido;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPedido;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPreparacion;
import pe.edu.utp.Cevicheria_GP.repository.AnulacionRepository;
import pe.edu.utp.Cevicheria_GP.repository.DetallePedidoRepository;
import pe.edu.utp.Cevicheria_GP.repository.PedidoRepository;

import java.util.List;
import java.util.Set;

/**
 * CUS-06: Actualizar Estado de Preparación (Monitor de Cocina).
 */
@Service
@RequiredArgsConstructor
public class CocinaService {

    private static final Set<EstadoPedido> ESTADOS_COCINA = Set.of(
            EstadoPedido.PENDIENTE,
            EstadoPedido.EN_PREPARACION
    );

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final AnulacionRepository anulacionRepository;

    @Transactional(readOnly = true)
    public List<Pedido> listarComandasActivas() {
        List<Pedido> comandas = pedidoRepository.findByEstadoInConDetalles(ESTADOS_COCINA);
        inicializarAnulaciones(comandas);
        return comandas;
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarComandasListas() {
        List<Pedido> listas = pedidoRepository.findByEstadoInConDetalles(Set.of(EstadoPedido.LISTO_PARA_SERVIR));
        inicializarAnulaciones(listas);
        return listas;
    }

    @Transactional(readOnly = true)
    public List<Anulacion> listarAnulacionesRecientes() {
        return anulacionRepository.findAllConRelacionesOrderByFechaHoraDesc();
    }

    @Transactional
    public Pedido iniciarPreparacion(Long idPedido) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));

        if (!EstadoPedido.PENDIENTE.equals(pedido.getEstado())) {
            throw new ReglaNegocioException("Solo se puede iniciar preparación de pedidos en estado PENDIENTE.");
        }

        pedido.setEstado(EstadoPedido.EN_PREPARACION);
        for (DetallePedido d : detallePedidoRepository.findByPedidoIdPedido(idPedido)) {
            if (EstadoPreparacion.PENDIENTE.equals(d.getEstadoPreparacion())) {
                d.setEstadoPreparacion(EstadoPreparacion.EN_PREPARACION);
                detallePedidoRepository.save(d);
            }
        }
        return pedidoRepository.save(pedido);
    }

    @Transactional
    public Pedido marcarListoParaServir(Long idPedido) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));

        if (!ESTADOS_COCINA.contains(pedido.getEstado())) {
            throw new ReglaNegocioException("El pedido no se encuentra en cocina (estado actual: " + pedido.getEstado() + ").");
        }

        for (DetallePedido d : detallePedidoRepository.findByPedidoIdPedido(idPedido)) {
            if (!EstadoPreparacion.ANULADO.equals(d.getEstadoPreparacion())) {
                d.setEstadoPreparacion(EstadoPreparacion.LISTO_PARA_SERVIR);
                detallePedidoRepository.save(d);
            }
        }

        pedido.setEstado(EstadoPedido.LISTO_PARA_SERVIR);
        return pedidoRepository.save(pedido);
    }

    @Transactional
    public Pedido marcarPorCobrar(Long idPedido) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));

        if (!EstadoPedido.LISTO_PARA_SERVIR.equals(pedido.getEstado())) {
            throw new ReglaNegocioException("El pedido debe estar LISTO_PARA_SERVIR antes de pasar a POR_COBRAR.");
        }

        pedido.setEstado(EstadoPedido.POR_COBRAR);
        return pedidoRepository.save(pedido);
    }

    private void inicializarAnulaciones(List<Pedido> pedidos) {
        for (Pedido p : pedidos) {
            for (DetallePedido d : p.getDetalles()) {
                d.getAnulaciones().size();
            }
        }
    }
}
