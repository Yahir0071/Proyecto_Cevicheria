package pe.edu.utp.Cevicheria_GP.service;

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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * CUS-07 (Liquidar Cuenta), CUS-08 (Procesar Pago) y CUS-09 (Emitir Comprobante).
 */
@Service
@RequiredArgsConstructor
public class PagoService {

    // A1 (POS): referencia y lote entre 4 y 30 caracteres alfanuméricos o guiones
    private static final Pattern PATRON_REFERENCIA_POS = Pattern.compile("^[A-Za-z0-9\\-/]{4,30}$");
    // A2 (Yape/Plin): número de operación entre 6 y 20 caracteres alfanuméricos o guiones
    private static final Pattern PATRON_OPERACION_BILLETERA = Pattern.compile("^[A-Za-z0-9\\-]{6,20}$");

    private final CuentaRepository cuentaRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final MesaRepository mesaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PagoRepository pagoRepository;
    private final ComprobanteRepository comprobanteRepository;

    @Transactional(readOnly = true)
    public List<Cuenta> listarCuentasAbiertas() {
        return cuentaRepository.findByEstadoConMesaOrderByFechaHoraAperturaAsc(EstadoCuenta.ABIERTA);
    }

    @Transactional(readOnly = true)
    public Comprobante obtenerComprobanteConRelaciones(Long idComprobante) {
        return comprobanteRepository.findByIdConRelaciones(idComprobante)
                .orElseThrow(() -> new ReglaNegocioException("El comprobante solicitado no existe."));
    }

    /**
     * CUS-07: Calcula subtotal, 18% IGV y total de una cuenta excluyendo anulaciones.
     * Política de precios de carta en Perú: los precios de carta incluyen IGV (sin duplicar impuesto).
     */
    @Transactional(readOnly = true)
    public ResumenCuentaDTO liquidarCuenta(Long idCuenta) {
        Cuenta cuenta = cuentaRepository.findById(idCuenta)
                .orElseThrow(() -> new ReglaNegocioException("La cuenta indicada no existe."));

        List<Pedido> pedidos = pedidoRepository.findByCuentaIdCuentaOrderByFechaHoraRegistroAsc(idCuenta);
        List<ResumenCuentaDTO.LineaResumenDTO> lineas = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Pedido pedido : pedidos) {
            if (EstadoPedido.ANULADO.equals(pedido.getEstado())) {
                continue;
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

        return ResumenCuentaDTO.builder()
                .idCuenta(cuenta.getIdCuenta())
                .idMesa(cuenta.getMesa().getIdMesa())
                .numeroMesa(cuenta.getMesa().getNumero())
                .subtotal(subtotal)
                .igv(igv)
                .total(total.setScale(2, RoundingMode.HALF_UP))
                .tasaIgv(tasaIgv)
                .lineas(lineas)
                .build();
    }

    /**
     * CUS-08 (Procesar Pago) + CUS-09 (Emitir Comprobante) dentro de una transacción atómica.
     */
    @Transactional
    public ResultadoPagoDTO procesarPago(ProcesarPagoRequest request, Long idCajero) {
        Cuenta cuenta = cuentaRepository.findById(request.getIdCuenta())
                .orElseThrow(() -> new ReglaNegocioException("La cuenta indicada no existe."));

        if (!EstadoCuenta.ABIERTA.equals(cuenta.getEstado())) {
            throw new ReglaNegocioException("La cuenta ya fue cerrada o anulada.");
        }

        // Precondición 2 de CUS-08: validar que los pedidos vigentes estén Listos para Servir o Por Cobrar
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

        // Actualizar pedidos vigentes a PAGADO, cerrar cuenta y liberar mesa a DISPONIBLE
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

        // CUS-09: Emitir Comprobante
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
                // Excepción E1 (CUS-08): Importe en efectivo insuficiente
                if (request.getMontoRecibido() == null || request.getMontoRecibido().compareTo(total) < 0) {
                    BigDecimal faltante = total.subtract(
                            request.getMontoRecibido() != null ? request.getMontoRecibido() : BigDecimal.ZERO);
                    throw new ReglaNegocioException(
                            "Monto insuficiente. Falta cubrir S/ " + faltante.setScale(2, RoundingMode.HALF_UP));
                }
            }
            case TARJETA_POS -> {
                // Flujo Alternativo A1 (CUS-08): validar código/longitud de referencia y lote POS
                String ref = request.getReferenciaOperacion() != null ? request.getReferenciaOperacion().trim() : "";
                if (!PATRON_REFERENCIA_POS.matcher(ref).matches()) {
                    throw new ReglaNegocioException(
                            "Referencia/lote POS inválido: debe tener entre 4 y 30 caracteres alfanuméricos.");
                }
            }
            case YAPE_PLIN -> {
                // Flujo Alternativo A2 (CUS-08): validar formato de número de operación y emisor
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
