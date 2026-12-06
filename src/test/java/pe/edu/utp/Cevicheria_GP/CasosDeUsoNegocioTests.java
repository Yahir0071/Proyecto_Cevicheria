package pe.edu.utp.Cevicheria_GP;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.dto.*;
import pe.edu.utp.Cevicheria_GP.exception.ReglaNegocioException;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.*;
import pe.edu.utp.Cevicheria_GP.repository.*;
import pe.edu.utp.Cevicheria_GP.service.*;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas de integración JUnit 5 de las reglas de negocio críticas (evidencia para sección 3.9.3).
 */
@SpringBootTest
@Transactional
class CasosDeUsoNegocioTests {

    @Autowired private IAccesoService accesoService;
    @Autowired private IPedidoService pedidoService;
    @Autowired private ICocinaService cocinaService;
    @Autowired private IPagoService pagoService;
    @Autowired private ICartaService cartaService;

    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MesaRepository mesaRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private PlatoRepository platoRepository;

    private Usuario mesero;
    private Usuario cajero;
    private Mesa mesa;
    private Plato platoDisponible;
    private Plato platoAgotado;

    @BeforeEach
    void prepararEscenario() {
        Rol rolMesero = rolRepository.save(Rol.builder().nombre("MESERO").build());
        Rol rolCajero = rolRepository.save(Rol.builder().nombre("CAJERO").build());

        mesero = usuarioRepository.save(Usuario.builder()
                .rol(rolMesero)
                .nombres("Carlos")
                .apellidos("Mendoza")
                .nombreUsuario("mesero_t")
                .claveHash(accesoService.codificarClave("1234"))
                .activo(true)
                .build());

        cajero = usuarioRepository.save(Usuario.builder()
                .rol(rolCajero)
                .nombres("Lucia")
                .apellidos("Fernandez")
                .nombreUsuario("cajero_t")
                .claveHash(accesoService.codificarClave("1234"))
                .activo(true)
                .build());

        mesa = mesaRepository.save(Mesa.builder().numero(1).capacidad((short) 4).estado(EstadoMesa.DISPONIBLE).build());
        Categoria cat = categoriaRepository.save(Categoria.builder().nombre("Ceviches").activo(true).build());

        platoDisponible = platoRepository.save(Plato.builder()
                .categoria(cat)
                .nombre("Ceviche Clásico")
                .precioActual(new BigDecimal("35.40"))
                .disponible(true)
                .activo(true)
                .build());

        platoAgotado = platoRepository.save(Plato.builder()
                .categoria(cat)
                .nombre("Ceviche de Conchas Negras")
                .precioActual(new BigDecimal("42.00"))
                .disponible(false)
                .activo(true)
                .build());
    }

    @Test
    void cus01_deberiaAutenticarConClaveValidaYRechazarInvalida() {
        Usuario autenticado = accesoService.autenticar("mesero_t", "1234");
        assertThat(autenticado.getRol().getNombre()).isEqualTo("MESERO");

        assertThatThrownBy(() -> accesoService.autenticar("mesero_t", "clave_mal"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Credenciales inválidas");
    }

    @Test
    void cus03_e2_deberiaFiltrarCantidadCeroYLiberarMesaVacia() {
        // Abrir mesa y liberarla sin pedidos (Excepción E2 de CUS-03)
        pedidoService.abrirMesa(mesa.getIdMesa());
        assertThat(mesaRepository.findById(mesa.getIdMesa()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.OCUPADA);
        pedidoService.liberarMesaSiVacia(mesa.getIdMesa());
        assertThat(mesaRepository.findById(mesa.getIdMesa()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);

        // Registrar comanda ignorando filas con cantidad 0 enviadas por formulario HTML
        RegistrarPedidoRequest req = RegistrarPedidoRequest.builder()
                .idMesa(mesa.getIdMesa())
                .items(List.of(
                        ItemPedidoRequest.builder().idPlato(platoAgotado.getIdPlato()).cantidad(0).build(),
                        ItemPedidoRequest.builder().idPlato(platoDisponible.getIdPlato()).cantidad(2).build()
                ))
                .build();

        Pedido pedido = pedidoService.registrarComanda(req, mesero.getIdUsuario());
        assertThat(pedido.getNumeroPedido()).startsWith("PED-");
        assertThat(pedido.getDetalles()).hasSize(1);
    }

    @Test
    void cus04_deberiaRechazarComandaCuandoPlatoEstaAgotado() {
        RegistrarPedidoRequest req = RegistrarPedidoRequest.builder()
                .idMesa(mesa.getIdMesa())
                .items(List.of(ItemPedidoRequest.builder()
                        .idPlato(platoAgotado.getIdPlato())
                        .cantidad(1)
                        .build()))
                .build();

        assertThatThrownBy(() -> pedidoService.registrarComanda(req, mesero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Plato agotado");
    }

    @Test
    void cus11_deberiaAnularTotalYParcialYBloquearSiCocinaYaMarcoListo() {
        RegistrarPedidoRequest req = RegistrarPedidoRequest.builder()
                .idMesa(mesa.getIdMesa())
                .items(List.of(ItemPedidoRequest.builder()
                        .idPlato(platoDisponible.getIdPlato())
                        .cantidad(3)
                        .indicaciones("Sin culantro")
                        .build()))
                .build();

        // 1. Anulación parcial actualiza cantidad vigente en memoria y BD
        Pedido pedido1 = pedidoService.registrarComanda(req, mesero.getIdUsuario());
        DetallePedido det1 = pedido1.getDetalles().get(0);
        pedidoService.anularDetalleParcial(det1.getIdDetallePedido(), 1, "Error de digitación: pidió solo 2", mesero.getIdUsuario());
        assertThat(det1.getCantidadVigente()).isEqualTo(2);

        // 2. Anulación total del resto libera la mesa
        pedidoService.anularPedidoTotal(pedido1.getIdPedido(), "Desistimiento del cliente: se retiró", mesero.getIdUsuario());
        assertThat(mesaRepository.findById(mesa.getIdMesa()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);

        // 3. Anulación bloqueada cuando cocina ya marcó LISTO_PARA_SERVIR (Excepción E1)
        Pedido pedido2 = pedidoService.registrarComanda(req, mesero.getIdUsuario());
        cocinaService.marcarListoParaServir(pedido2.getIdPedido());

        assertThatThrownBy(() -> pedidoService.anularPedidoTotal(pedido2.getIdPedido(), "Error", mesero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Acción no permitida");
    }

    @Test
    void cus07_08_09_deberiaValidarPrecondicionCocinaFormatosPagoYProcesarCobroConBoleta() {
        RegistrarPedidoRequest req = RegistrarPedidoRequest.builder()
                .idMesa(mesa.getIdMesa())
                .items(List.of(ItemPedidoRequest.builder()
                        .idPlato(platoDisponible.getIdPlato())
                        .cantidad(2) // 2 x 35.40 = 70.80 (Subtotal 60.00 + IGV 10.80)
                        .build()))
                .build();

        Pedido pedido = pedidoService.registrarComanda(req, mesero.getIdUsuario());
        Long idCuenta = pedido.getCuenta().getIdCuenta();

        // Precondición 2 CUS-08: no permite cobrar mientras el pedido sigue EN_PREPARACION
        ProcesarPagoRequest pagoPrematuro = ProcesarPagoRequest.builder()
                .idCuenta(idCuenta)
                .metodoPago(MetodoPago.EFECTIVO)
                .montoRecibido(new BigDecimal("100.00"))
                .build();
        assertThatThrownBy(() -> pagoService.procesarPago(pagoPrematuro, cajero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("en preparación en cocina");

        // Cocina marca listo y mesero pasa a POR_COBRAR
        cocinaService.marcarListoParaServir(pedido.getIdPedido());
        pedidoService.marcarPorCobrar(pedido.getIdPedido());

        ResumenCuentaDTO resumen = pagoService.liquidarCuenta(idCuenta);
        assertThat(resumen.getSubtotal()).isEqualByComparingTo("60.00");
        assertThat(resumen.getIgv()).isEqualByComparingTo("10.80");
        assertThat(resumen.getTotal()).isEqualByComparingTo("70.80");

        // Excepción E1 (CUS-08): Efectivo insuficiente
        ProcesarPagoRequest pagoInsuficiente = ProcesarPagoRequest.builder()
                .idCuenta(idCuenta)
                .metodoPago(MetodoPago.EFECTIVO)
                .montoRecibido(new BigDecimal("50.00"))
                .build();
        assertThatThrownBy(() -> pagoService.procesarPago(pagoInsuficiente, cajero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Monto insuficiente");

        // Flujo Alternativo A1 (POS): referencia demasiado corta debe rechazarse
        ProcesarPagoRequest posInvalido = ProcesarPagoRequest.builder()
                .idCuenta(idCuenta)
                .metodoPago(MetodoPago.TARJETA_POS)
                .referenciaOperacion("12")
                .build();
        assertThatThrownBy(() -> pagoService.procesarPago(posInvalido, cajero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Referencia/lote POS inválido");

        // Flujo Alternativo A2 (Yape/Plin): operación demasiado corta debe rechazarse
        ProcesarPagoRequest yapeInvalido = ProcesarPagoRequest.builder()
                .idCuenta(idCuenta)
                .metodoPago(MetodoPago.YAPE_PLIN)
                .referenciaOperacion("123")
                .nombreEmisor("Juan")
                .build();
        assertThatThrownBy(() -> pagoService.procesarPago(yapeInvalido, cajero.getIdUsuario()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Número de operación Yape/Plin inválido");

        // Flujo Normal (CUS-08 + CUS-09): Pago con S/ 100.00 -> vuelto S/ 29.20, Boleta B001-00000001 y mesa DISPONIBLE
        ProcesarPagoRequest pagoValido = ProcesarPagoRequest.builder()
                .idCuenta(idCuenta)
                .metodoPago(MetodoPago.EFECTIVO)
                .montoRecibido(new BigDecimal("100.00"))
                .tipoComprobante(TipoComprobante.BOLETA)
                .build();
        ResultadoPagoDTO resultado = pagoService.procesarPago(pagoValido, cajero.getIdUsuario());

        assertThat(resultado.getVuelto()).isEqualByComparingTo("29.20");
        assertThat(resultado.getComprobante().getNumeroCompleto()).isEqualTo("B001-00000001");
        assertThat(mesaRepository.findById(mesa.getIdMesa()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);
    }

    @Test
    void cus10_deberiaGestionarCategoriasYPlatos() {
        Categoria nueva = cartaService.guardarCategoria(null, "Postres Marinos", "Postres criollos", true);
        assertThat(nueva.getIdCategoria()).isNotNull();

        cartaService.cambiarEstadoCategoria(nueva.getIdCategoria(), false);
        assertThat(categoriaRepository.findById(nueva.getIdCategoria()).orElseThrow().getActivo()).isFalse();

        // Evitar duplicados de categoría (case-insensitive)
        assertThatThrownBy(() -> cartaService.guardarCategoria(null, "postres marinos", "Otro", true))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Ya existe una categoría");
    }
}
