package pe.edu.utp.Cevicheria_GP;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.*;
import pe.edu.utp.Cevicheria_GP.repository.*;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class RepositoryMappingTests {

    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MesaRepository mesaRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private PlatoRepository platoRepository;
    @Autowired private CuentaRepository cuentaRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private AnulacionRepository anulacionRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private PagoRepository pagoRepository;
    @Autowired private ComprobanteRepository comprobanteRepository;

    @Test
    void deberiaPersistirYConsultarCadenaCompletaDelDominio() {
        Rol rolMesero = rolRepository.save(Rol.builder().nombre("MESERO_TEST").descripcion("Test").build());
        Usuario mesero = usuarioRepository.save(Usuario.builder()
                .rol(rolMesero)
                .nombres("Carlos")
                .apellidos("Mendoza")
                .nombreUsuario("mesero_test")
                .claveHash("$2a$10$hashDePrueba")
                .build());

        Mesa mesa = mesaRepository.save(Mesa.builder().numero(99).capacidad((short) 4).estado(EstadoMesa.OCUPADA).build());
        Categoria cat = categoriaRepository.save(Categoria.builder().nombre("Ceviches Test").build());
        Plato plato = platoRepository.save(Plato.builder()
                .categoria(cat)
                .nombre("Ceviche Clásico Test")
                .precioActual(new BigDecimal("32.00"))
                .disponible(true)
                .build());

        Cuenta cuenta = cuentaRepository.save(Cuenta.builder().mesa(mesa).build());

        Pedido pedido = Pedido.builder()
                .mesa(mesa)
                .mesero(mesero)
                .cuenta(cuenta)
                .numeroPedido("PED-0001")
                .estado(EstadoPedido.EN_PREPARACION)
                .build();
        DetallePedido detalle = DetallePedido.builder()
                .plato(plato)
                .cantidad(2)
                .precioUnitario(plato.getPrecioActual())
                .indicaciones("Sin culantro")
                .estadoPreparacion(EstadoPreparacion.EN_PREPARACION)
                .build();
        pedido.agregarDetalle(detalle);
        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        assertThat(pedidoGuardado.getIdPedido()).isNotNull();
        assertThat(pedidoGuardado.getDetalles()).hasSize(1);

        Anulacion anulacion = anulacionRepository.save(Anulacion.builder()
                .detallePedido(pedidoGuardado.getDetalles().get(0))
                .mesero(mesero)
                .cantidad(1)
                .motivo("Desistimiento parcial")
                .build());
        assertThat(anulacion.getIdAnulacion()).isNotNull();

        Cliente cliente = clienteRepository.save(Cliente.builder()
                .tipoDocumento(TipoDocumento.DNI)
                .numeroDocumento("70123456")
                .nombreRazonSocial("Juan Perez")
                .build());

        Pago pago = pagoRepository.save(Pago.builder()
                .cuenta(cuenta)
                .cajero(mesero)
                .metodoPago(MetodoPago.EFECTIVO)
                .montoPagado(new BigDecimal("32.00"))
                .montoRecibido(new BigDecimal("50.00"))
                .build());
        assertThat(pago.calcularVuelto()).isEqualByComparingTo("18.00");

        Comprobante comprobante = comprobanteRepository.save(Comprobante.builder()
                .cuenta(cuenta)
                .cliente(cliente)
                .tipo(TipoComprobante.BOLETA)
                .serie("B001")
                .correlativo(1)
                .subtotal(new BigDecimal("27.12"))
                .igv(new BigDecimal("4.88"))
                .total(new BigDecimal("32.00"))
                .build());
        assertThat(comprobante.getNumeroCompleto()).isEqualTo("B001-00000001");
        assertThat(comprobanteRepository.obtenerUltimoCorrelativo(TipoComprobante.BOLETA, "B001")).isEqualTo(1);
    }
}
