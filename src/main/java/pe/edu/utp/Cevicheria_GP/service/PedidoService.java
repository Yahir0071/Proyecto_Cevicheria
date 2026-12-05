package pe.edu.utp.Cevicheria_GP.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.dto.ItemPedidoRequest;
import pe.edu.utp.Cevicheria_GP.dto.RegistrarPedidoRequest;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoCuenta;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoMesa;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPedido;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPreparacion;
import pe.edu.utp.Cevicheria_GP.repository.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implementación de IPedidoService (CUS-02, CUS-03, CUS-04, CUS-05 y CUS-11).
 */
@Service
@RequiredArgsConstructor
public class PedidoService implements IPedidoService {

    private static final Set<EstadoPedido> ESTADOS_ACTIVOS = Set.of(
            EstadoPedido.PENDIENTE,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO_PARA_SERVIR,
            EstadoPedido.POR_COBRAR
    );

    private static final Set<EstadoPedido> ESTADOS_ANULABLES = Set.of(
            EstadoPedido.PENDIENTE,
            EstadoPedido.EN_PREPARACION
    );

    private final MesaRepository mesaRepository;
    private final PlatoRepository platoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CuentaRepository cuentaRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final AnulacionRepository anulacionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Mesa> listarMesas() {
        return mesaRepository.findAllByOrderByNumeroAsc();
    }

    @Override
    @Transactional
    public Mesa abrirMesa(Long idMesa) {
        Mesa mesa = mesaRepository.findById(idMesa)
                .orElseThrow(() -> new ReglaNegocioException("La mesa seleccionada no existe."));

        if (EstadoMesa.DISPONIBLE.equals(mesa.getEstado())) {
            mesa.setEstado(EstadoMesa.OCUPADA);
            mesaRepository.save(mesa);
        }

        cuentaRepository.findFirstByMesaIdMesaAndEstadoOrderByFechaHoraAperturaDesc(idMesa, EstadoCuenta.ABIERTA)
                .orElseGet(() -> cuentaRepository.save(Cuenta.builder()
                        .mesa(mesa)
                        .fechaHoraApertura(OffsetDateTime.now())
                        .estado(EstadoCuenta.ABIERTA)
                        .tasaIgv(new BigDecimal("0.1800"))
                        .build()));

        return mesa;
    }

    /**
     * Excepción E2 de CUS-03: permite descartar/liberar una mesa recién ocupada que aún no tiene pedidos vigentes.
     */
    @Override
    @Transactional
    public Mesa liberarMesaSiVacia(Long idMesa) {
        Mesa mesa = mesaRepository.findById(idMesa)
                .orElseThrow(() -> new ReglaNegocioException("La mesa seleccionada no existe."));

        List<Pedido> activos = pedidoRepository.findByMesaIdMesaAndEstadoInOrderByFechaHoraRegistroDesc(idMesa, ESTADOS_ACTIVOS);
        if (!activos.isEmpty()) {
            throw new ReglaNegocioException(
                    "No se puede liberar la mesa " + mesa.getNumero()
                            + " porque tiene pedidos activos. Debe anularlos o cobrarlos primero.");
        }

        cuentaRepository.findFirstByMesaIdMesaAndEstadoOrderByFechaHoraAperturaDesc(idMesa, EstadoCuenta.ABIERTA)
                .ifPresent(cuenta -> {
                    cuenta.setEstado(EstadoCuenta.ANULADA);
                    cuentaRepository.save(cuenta);
                });

        mesa.setEstado(EstadoMesa.DISPONIBLE);
        return mesaRepository.save(mesa);
    }

    @Override
    @Transactional
    public Pedido registrarComanda(RegistrarPedidoRequest request, Long idMesero) {
        if (request == null || request.getItems() == null) {
            throw new ReglaNegocioException("La comanda debe contener al menos un plato.");
        }

        // Permitir formularios que envían platos con cantidad 0/vacía, rechazando negativos
        for (ItemPedidoRequest item : request.getItems()) {
            if (item != null && item.getCantidad() != null && item.getCantidad() < 0) {
                throw new ReglaNegocioException("La cantidad de un plato no puede ser negativa.");
            }
        }

        List<ItemPedidoRequest> itemsValidos = request.getItems().stream()
                .filter(i -> i != null && i.getIdPlato() != null && i.getCantidad() != null && i.getCantidad() > 0)
                .toList();

        if (itemsValidos.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar al menos un plato con cantidad mayor a cero.");
        }

        Mesa mesa = abrirMesa(request.getIdMesa());

        Usuario mesero = usuarioRepository.findById(idMesero)
                .orElseThrow(() -> new ReglaNegocioException("El mesero responsable no existe."));

        Cuenta cuenta = cuentaRepository
                .findFirstByMesaIdMesaAndEstadoOrderByFechaHoraAperturaDesc(mesa.getIdMesa(), EstadoCuenta.ABIERTA)
                .orElseThrow(() -> new ReglaNegocioException("No se encontró una cuenta abierta para la mesa."));

        // Correlativo temporal único antes de asignar el correlativo basado en la secuencia IDENTITY de BD
        String numeroTemporal = "TMP-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        Pedido pedido = Pedido.builder()
                .mesa(mesa)
                .mesero(mesero)
                .cuenta(cuenta)
                .numeroPedido(numeroTemporal)
                .fechaHoraRegistro(OffsetDateTime.now())
                .estado(EstadoPedido.EN_PREPARACION)
                .build();

        // CUS-04: Verificar disponibilidad de todos los platos antes de persistir
        for (ItemPedidoRequest item : itemsValidos) {
            Plato plato = platoRepository.findById(item.getIdPlato())
                    .orElseThrow(() -> new ReglaNegocioException("Uno de los platos seleccionados no existe."));

            // Excepción E1 (CUS-04): Plato agotado o inactivo
            if (!plato.estaDisponibleParaVenta()) {
                throw new ReglaNegocioException(
                        "Plato agotado o no disponible en cocina: " + plato.getNombre()
                                + ". Retire el ítem o consulte un reemplazo con el cliente.");
            }

            DetallePedido detalle = DetallePedido.builder()
                    .plato(plato)
                    .cantidad(item.getCantidad())
                    .precioUnitario(plato.getPrecioActual())
                    .indicaciones(item.getIndicaciones() != null && !item.getIndicaciones().isBlank()
                            ? item.getIndicaciones().trim()
                            : null)
                    .estadoPreparacion(EstadoPreparacion.EN_PREPARACION)
                    .build();

            pedido.agregarDetalle(detalle);
        }

        // Persistencia atómica cabecera + detalles en cascada; correlativo sin colisiones basado en idPedido
        Pedido guardado = pedidoRepository.saveAndFlush(pedido);
        guardado.setNumeroPedido(String.format("PED-%04d", guardado.getIdPedido()));
        return pedidoRepository.save(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pedido> listarPedidosActivosDeMesa(Long idMesa) {
        List<Pedido> pedidos = pedidoRepository.findByMesaYEstadosConDetalles(idMesa, ESTADOS_ACTIVOS);
        // Inicializar anulaciones dentro de la transacción para evitar LazyInitializationException en Thymeleaf
        for (Pedido p : pedidos) {
            for (DetallePedido d : p.getDetalles()) {
                d.getAnulaciones().size();
            }
        }
        return pedidos;
    }

    @Override
    @Transactional
    public Pedido marcarPorCobrar(Long idPedido) {
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("El pedido indicado no existe."));

        if (!EstadoPedido.LISTO_PARA_SERVIR.equals(pedido.getEstado())) {
            throw new ReglaNegocioException(
                    "Solo los pedidos en estado LISTO_PARA_SERVIR pueden pasar a POR_COBRAR.");
        }

        pedido.setEstado(EstadoPedido.POR_COBRAR);
        return pedidoRepository.save(pedido);
    }

    @Override
    @Transactional
    public Pedido anularPedidoTotal(Long idPedido, String motivo, Long idMesero) {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Debe ingresar el motivo y justificación de la anulación.");
        }

        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("El pedido indicado no existe."));

        // Excepción E1 (CUS-11): Bloqueo si cocina ya finalizó la preparación
        if (!ESTADOS_ANULABLES.contains(pedido.getEstado())) {
            throw new ReglaNegocioException(
                    "Acción no permitida: el pedido ya ha sido elaborado por cocina o cerrado. "
                            + "Para cancelar este consumo, se requiere autorización presencial de Administración.");
        }

        Usuario mesero = usuarioRepository.findById(idMesero)
                .orElseThrow(() -> new ReglaNegocioException("El mesero responsable no existe."));

        List<DetallePedido> detalles = detallePedidoRepository.findByPedidoIdPedido(pedido.getIdPedido());
        for (DetallePedido detalle : detalles) {
            int vigente = detalle.getCantidadVigente();
            if (vigente > 0) {
                Anulacion anulacion = anulacionRepository.save(Anulacion.builder()
                        .detallePedido(detalle)
                        .mesero(mesero)
                        .fechaHora(OffsetDateTime.now())
                        .cantidad(vigente)
                        .motivo(motivo.trim())
                        .build());
                detalle.getAnulaciones().add(anulacion);
            }
            detalle.setEstadoPreparacion(EstadoPreparacion.ANULADO);
            detallePedidoRepository.save(detalle);
        }

        pedido.setEstado(EstadoPedido.ANULADO);
        Pedido anulado = pedidoRepository.save(pedido);

        liberarMesaSiSinConsumosVigentes(pedido.getCuenta(), pedido.getMesa());
        return anulado;
    }

    @Override
    @Transactional
    public Anulacion anularDetalleParcial(Long idDetallePedido, int cantidadAnular, String motivo, Long idMesero) {
        if (cantidadAnular <= 0) {
            throw new ReglaNegocioException("La cantidad a anular debe ser mayor a cero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Debe ingresar el motivo y justificación de la anulación.");
        }

        DetallePedido detalle = detallePedidoRepository.findById(idDetallePedido)
                .orElseThrow(() -> new ReglaNegocioException("El detalle de pedido no existe."));

        Pedido pedido = detalle.getPedido();
        if (!ESTADOS_ANULABLES.contains(pedido.getEstado())
                || EstadoPreparacion.LISTO_PARA_SERVIR.equals(detalle.getEstadoPreparacion())) {
            throw new ReglaNegocioException(
                    "Acción no permitida: el plato ya fue elaborado por cocina.");
        }

        int vigente = detalle.getCantidadVigente();
        if (cantidadAnular > vigente) {
            throw new ReglaNegocioException("No se puede anular más unidades (" + cantidadAnular
                    + ") de las vigentes (" + vigente + ").");
        }

        Usuario mesero = usuarioRepository.findById(idMesero)
                .orElseThrow(() -> new ReglaNegocioException("El mesero responsable no existe."));

        Anulacion anulacion = anulacionRepository.save(Anulacion.builder()
                .detallePedido(detalle)
                .mesero(mesero)
                .fechaHora(OffsetDateTime.now())
                .cantidad(cantidadAnular)
                .motivo(motivo.trim())
                .build());

        // Mantener sincronizada la colección en memoria dentro de la misma transacción
        detalle.getAnulaciones().add(anulacion);

        if (cantidadAnular == vigente) {
            detalle.setEstadoPreparacion(EstadoPreparacion.ANULADO);
            detallePedidoRepository.save(detalle);
        }

        List<DetallePedido> todos = detallePedidoRepository.findByPedidoIdPedido(pedido.getIdPedido());
        boolean todosAnulados = todos.stream()
                .allMatch(d -> EstadoPreparacion.ANULADO.equals(d.getEstadoPreparacion()));
        if (todosAnulados) {
            pedido.setEstado(EstadoPedido.ANULADO);
            pedidoRepository.save(pedido);
            liberarMesaSiSinConsumosVigentes(pedido.getCuenta(), pedido.getMesa());
        }

        return anulacion;
    }

    private void liberarMesaSiSinConsumosVigentes(Cuenta cuenta, Mesa mesa) {
        if (cuenta == null || mesa == null) {
            return;
        }
        List<Pedido> pedidosCuenta = pedidoRepository.findByCuentaIdCuentaOrderByFechaHoraRegistroAsc(cuenta.getIdCuenta());
        boolean hayVigentes = pedidosCuenta.stream()
                .anyMatch(p -> !EstadoPedido.ANULADO.equals(p.getEstado()) && !EstadoPedido.PAGADO.equals(p.getEstado()));
        if (!hayVigentes) {
            cuenta.setEstado(EstadoCuenta.ANULADA);
            cuentaRepository.save(cuenta);
            mesa.setEstado(EstadoMesa.DISPONIBLE);
            mesaRepository.save(mesa);
        }
    }
}
