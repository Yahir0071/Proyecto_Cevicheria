package pe.edu.utp.Cevicheria_GP.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.dto.ProcesarPagoRequest;
import pe.edu.utp.Cevicheria_GP.dto.ResultadoPagoDTO;
import pe.edu.utp.Cevicheria_GP.dto.ResumenCuentaDTO;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.*;
import pe.edu.utp.Cevicheria_GP.repository.*;
import pe.edu.utp.Cevicheria_GP.service.IPagoService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Implementación de IPagoService (CUS-07, CUS-08 y CUS-09).
 */
@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements IPagoService {

    private static final Pattern PATRON_REFERENCIA_POS = Pattern.compile("^[A-Za-z0-9\\-/]{4,30}$");
    private static final Pattern PATRON_OPERACION_BILLETERA = Pattern.compile("^[A-Za-z0-9\\-]{6,20}$");

    private final CuentaRepository cuentaRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final MesaRepository mesaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PagoRepository pagoRepository;
    private final ComprobanteRepository comprobanteRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Cuenta> listarCuentasAbiertas() {
        return cuentaRepository.findByEstadoConMesaOrderByFechaHoraAperturaAsc(EstadoCuenta.ABIERTA);
    }

    @Override
    @Transactional(readOnly = true)
    public Comprobante obtenerComprobanteConRelaciones(Long idComprobante) {
        return comprobanteRepository.findByIdConRelaciones(idComprobante)
                .orElseThrow(() -> new ReglaNegocioException("El comprobante solicitado no existe."));
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenCuentaDTO liquidarCuenta(Long idCuenta) {
        Cuenta cuenta = cuentaRepository.findById(idCuenta)
                .orElseThrow(() -> new ReglaNegocioException("La cuenta indicada no existe."));

        List<Pedido> pedidos = pedidoRepository.findByCuentaIdCuentaOrderByFechaHoraRegistroAsc(idCuenta);
        List<ResumenCuentaDTO.LineaResumenDTO> lineas = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        boolean hayEnCocina = false;
        boolean hayCobrables = false;

        for (Pedido pedido : pedidos) {
            if (EstadoPedido.ANULADO.equals(pedido.getEstado())) {
                continue;
            }
            if (EstadoPedido.PENDIENTE.equals(pedido.getEstado()) || EstadoPedido.EN_PREPARACION.equals(pedido.getEstado())) {
                hayEnCocina = true;
            }
            if (EstadoPedido.LISTO_PARA_SERVIR.equals(pedido.getEstado()) || EstadoPedido.POR_COBRAR.equals(pedido.getEstado())) {
                hayCobrables = true;
            }
            List<DetallePedido> detalles = detallePedidoRepository.findByPedidoIdPedido(pedido.getIdPedido());
            for (DetallePedido d : detalles) {
                int vigente = d.getCantidadVigente();
                if (vigente <= 0) {
                    continue;
                }
                BigDecimal importe = d.getImporteVigente().setScale(2, RoundingMode.HALF_UP);
                total = total.add(importe);
                lineas.add(ResumenCuentaDTO.LineaResumenDTO.builder()
                        .idDetallePedido(d.getIdDetallePedido())
                        .nombrePlato(d.getPlato().getNombre())
                        .cantidadVigente(vigente)
                        .precioUnitario(d.getPrecioUnitario())
                        .importe(importe)
                        .build());
            }
        }

        BigDecimal tasaIgv = cuenta.getTasaIgv() != null ? cuenta.getTasaIgv() : new BigDecimal("0.1800");
        BigDecimal divisor = BigDecimal.ONE.add(tasaIgv);
        BigDecimal subtotal = total.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);

        boolean listaParaCobrar = true;
        String motivoNoCobrable = null;
        if (!EstadoCuenta.ABIERTA.equals(cuenta.getEstado())) {
            listaParaCobrar = false;
            motivoNoCobrable = "La cuenta ya se encuentra cerrada o anulada.";
        } else if (total.compareTo(BigDecimal.ZERO) <= 0) {
            listaParaCobrar = false;
            motivoNoCobrable = "Esta mesa aún no tiene consumos vigentes registrados.";
        } else if (hayEnCocina) {
            listaParaCobrar = false;
            motivoNoCobrable = "Existen pedidos aún en preparación en cocina. Espere a que cocina los marque como Listo para Servir.";
        } else if (!hayCobrables) {
            listaParaCobrar = false;
            motivoNoCobrable = "La mesa no cuenta con pedidos en estado Listo para Servir o Por Cobrar.";
        }

        return ResumenCuentaDTO.builder()
                .idCuenta(cuenta.getIdCuenta())
                .idMesa(cuenta.getMesa().getIdMesa())
                .numeroMesa(cuenta.getMesa().getNumero())
                .subtotal(subtotal)
                .igv(igv)
                .total(total.setScale(2, RoundingMode.HALF_UP))
                .tasaIgv(tasaIgv)
                .listaParaCobrar(listaParaCobrar)
                .motivoNoCobrable(motivoNoCobrable)
                .lineas(lineas)
                .build();
    }

    @Override
    @Transactional
    public ResultadoPagoDTO procesarPago(ProcesarPagoRequest request, Long idCajero) {
        Cuenta cuenta = cuentaRepository.findById(request.getIdCuenta())
                .orElseThrow(() -> new ReglaNegocioException("La cuenta indicada no existe."));

        if (!EstadoCuenta.ABIERTA.equals(cuenta.getEstado())) {
            throw new ReglaNegocioException("La cuenta ya fue cerrada o anulada.");
        }

        List<Pedido> pedidos = pedidoRepository.findByCuentaIdCuentaOrderByFechaHoraRegistroAsc(cuenta.getIdCuenta());
        boolean hayEnCocina = pedidos.stream().anyMatch(p ->
                EstadoPedido.PENDIENTE.equals(p.getEstado()) || EstadoPedido.EN_PREPARACION.equals(p.getEstado()));
        if (hayEnCocina) {
            throw new ReglaNegocioException(
                    "Existen pedidos aún en preparación en cocina. Espere a que cocina los marque como "
                            + "Listo para Servir o anúlelos antes de cobrar.");
        }

        boolean hayCobrables = pedidos.stream().anyMatch(p ->
                EstadoPedido.LISTO_PARA_SERVIR.equals(p.getEstado()) || EstadoPedido.POR_COBRAR.equals(p.getEstado()));
        if (!hayCobrables) {
            throw new ReglaNegocioException(
                    "La mesa no cuenta con pedidos en estado Listo para Servir o Por Cobrar.");
        }

        ResumenCuentaDTO resumen = liquidarCuenta(cuenta.getIdCuenta());
        if (resumen.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("La cuenta no tiene consumos vigentes por cobrar.");
        }

        Usuario cajero = usuarioRepository.findById(idCajero)
                .orElseThrow(() -> new ReglaNegocioException("El cajero responsable no existe."));

        validarModalidadPago(request, resumen.getTotal());

        Pago pago = pagoRepository.save(Pago.builder()
                .cuenta(cuenta)
                .cajero(cajero)
                .fechaHora(OffsetDateTime.now())
                .metodoPago(request.getMetodoPago())
                .montoPagado(resumen.getTotal())
                .montoRecibido(MetodoPago.EFECTIVO.equals(request.getMetodoPago())
                        ? request.getMontoRecibido()
                        : resumen.getTotal())
                .referenciaOperacion(request.getReferenciaOperacion() != null ? request.getReferenciaOperacion().trim() : null)
                .nombreEmisor(request.getNombreEmisor() != null ? request.getNombreEmisor().trim() : null)
                .build());

        for (Pedido pedido : pedidos) {
            if (!EstadoPedido.ANULADO.equals(pedido.getEstado())) {
                pedido.setEstado(EstadoPedido.PAGADO);
                pedidoRepository.save(pedido);
            }
        }

        cuenta.setEstado(EstadoCuenta.CERRADA);
        cuentaRepository.save(cuenta);

        Mesa mesa = cuenta.getMesa();
        mesa.setEstado(EstadoMesa.DISPONIBLE);
        mesaRepository.save(mesa);

        Comprobante comprobante = emitirComprobante(cuenta, resumen, request);

        return ResultadoPagoDTO.builder()
                .pago(pago)
                .comprobante(comprobante)
                .vuelto(pago.calcularVuelto())
                .build();
    }

    private void validarModalidadPago(ProcesarPagoRequest request, BigDecimal total) {
        if (request.getMetodoPago() == null) {
            throw new ReglaNegocioException("Debe seleccionar una modalidad de pago.");
        }
        switch (request.getMetodoPago()) {
            case EFECTIVO -> {
                if (request.getMontoRecibido() == null || request.getMontoRecibido().compareTo(total) < 0) {
                    BigDecimal faltante = total.subtract(
                            request.getMontoRecibido() != null ? request.getMontoRecibido() : BigDecimal.ZERO);
                    throw new ReglaNegocioException(
                            "Monto insuficiente. Falta cubrir S/ " + faltante.setScale(2, RoundingMode.HALF_UP));
                }
            }
            case TARJETA_POS -> {
                String ref = request.getReferenciaOperacion() != null ? request.getReferenciaOperacion().trim() : "";
                if (!PATRON_REFERENCIA_POS.matcher(ref).matches()) {
                    throw new ReglaNegocioException(
                            "Referencia/lote POS inválido: debe tener entre 4 y 30 caracteres alfanuméricos.");
                }
            }
            case YAPE_PLIN -> {
                String op = request.getReferenciaOperacion() != null ? request.getReferenciaOperacion().trim() : "";
                if (!PATRON_OPERACION_BILLETERA.matcher(op).matches()) {
                    throw new ReglaNegocioException(
                            "Número de operación Yape/Plin inválido: debe tener entre 6 y 20 caracteres alfanuméricos.");
                }
                if (request.getNombreEmisor() == null || request.getNombreEmisor().trim().length() < 2) {
                    throw new ReglaNegocioException("Debe ingresar el nombre completo del emisor de Yape/Plin.");
                }
            }
        }
    }

    private Comprobante emitirComprobante(Cuenta cuenta, ResumenCuentaDTO resumen, ProcesarPagoRequest request) {
        TipoComprobante tipo = request.getTipoComprobante() != null
                ? request.getTipoComprobante()
                : TipoComprobante.BOLETA;
        String serie = TipoComprobante.FACTURA.equals(tipo) ? "F001" : "B001";

        Cliente cliente = resolverClienteParaComprobante(tipo, request);
        Integer ultimo = comprobanteRepository.obtenerUltimoCorrelativo(tipo, serie);
        int siguienteCorrelativo = (ultimo != null ? ultimo : 0) + 1;

        return comprobanteRepository.save(Comprobante.builder()
                .cuenta(cuenta)
                .cliente(cliente)
                .tipo(tipo)
                .serie(serie)
                .correlativo(siguienteCorrelativo)
                .fechaHoraEmision(OffsetDateTime.now())
                .subtotal(resumen.getSubtotal())
                .igv(resumen.getIgv())
                .total(resumen.getTotal())
                .estadoEmision(EstadoEmision.EMITIDO)
                .build());
    }

    private Cliente resolverClienteParaComprobante(TipoComprobante tipo, ProcesarPagoRequest request) {
        boolean tieneDoc = request.getTipoDocumentoCliente() != null
                && request.getNumeroDocumentoCliente() != null
                && !request.getNumeroDocumentoCliente().isBlank();

        if (TipoComprobante.FACTURA.equals(tipo)) {
            String numDoc = request.getNumeroDocumentoCliente() != null ? request.getNumeroDocumentoCliente().trim() : "";
            if (!TipoDocumento.RUC.equals(request.getTipoDocumentoCliente())
                    || !numDoc.matches("^\\d{11}$")
                    || request.getNombreRazonSocialCliente() == null
                    || request.getNombreRazonSocialCliente().isBlank()) {
                throw new ReglaNegocioException(
                        "Para emitir una Factura se requiere un RUC válido de 11 dígitos numéricos y Razón Social.");
            }
        }

        if (!tieneDoc) {
            return null;
        }

        String numDoc = request.getNumeroDocumentoCliente().trim();
        return clienteRepository.findByTipoDocumentoAndNumeroDocumento(request.getTipoDocumentoCliente(), numDoc)
                .orElseGet(() -> clienteRepository.save(Cliente.builder()
                        .tipoDocumento(request.getTipoDocumentoCliente())
                        .numeroDocumento(numDoc)
                        .nombreRazonSocial(request.getNombreRazonSocialCliente() != null && !request.getNombreRazonSocialCliente().isBlank()
                                ? request.getNombreRazonSocialCliente().trim()
                                : "Cliente General")
                        .direccion(request.getDireccionCliente())
                        .correo(request.getCorreoCliente())
                        .build()));
    }
}
