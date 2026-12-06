package pe.edu.utp.Cevicheria_GP;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pe.edu.utp.Cevicheria_GP.dto.ItemPedidoRequest;
import pe.edu.utp.Cevicheria_GP.dto.ProcesarPagoRequest;
import pe.edu.utp.Cevicheria_GP.dto.RegistrarPedidoRequest;
import pe.edu.utp.Cevicheria_GP.dto.ResultadoPagoDTO;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.*;
import pe.edu.utp.Cevicheria_GP.repository.*;
import pe.edu.utp.Cevicheria_GP.service.*;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba SIN @Transactional a nivel de clase para simular exactamente spring.jpa.open-in-view=false
 * y verificar que ninguna vista Thymeleaf sufrirá LazyInitializationException.
 */
@SpringBootTest
class SinOpenInViewTests {

    @Autowired private IAccesoService accesoService;
    @Autowired private IPedidoService pedidoService;
    @Autowired private ICocinaService cocinaService;
    @Autowired private IPagoService pagoService;

    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MesaRepository mesaRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private PlatoRepository platoRepository;

    @Test
    void consultasParaVistasDebenCargarRelacionesSinLazyInitializationException() {
        Rol rol = rolRepository.save(Rol.builder().nombre("MESERO_LAZY").build());
        Usuario user = usuarioRepository.save(Usuario.builder()
                .rol(rol)
                .nombres("Ana")
                .apellidos("Lopez")
                .nombreUsuario("ana_lazy")
                .claveHash(accesoService.codificarClave("1234"))
                .activo(true)
                .build());

        Mesa mesa = mesaRepository.save(Mesa.builder().numero(77).capacidad((short) 4).estado(EstadoMesa.DISPONIBLE).build());
        Categoria cat = categoriaRepository.save(Categoria.builder().nombre("Cat Lazy").activo(true).build());
        Plato plato = platoRepository.save(Plato.builder()
                .categoria(cat)
                .nombre("Tiradito Lazy")
                .precioActual(new BigDecimal("35.40"))
                .disponible(true)
                .activo(true)
                .build());

        Pedido p = pedidoService.registrarComanda(RegistrarPedidoRequest.builder()
                .idMesa(mesa.getIdMesa())
                .items(List.of(ItemPedidoRequest.builder().idPlato(plato.getIdPlato()).cantidad(2).build()))
                .build(), user.getIdUsuario());

        // 1. Vista Salón (fuera de transacción)
        List<Pedido> activosSalon = pedidoService.listarPedidosActivosDeMesa(mesa.getIdMesa());
        assertThat(activosSalon).isNotEmpty();
        assertThat(activosSalon.get(0).getMesa().getNumero()).isEqualTo(77);
        assertThat(activosSalon.get(0).getMesero().getNombreCompleto()).isEqualTo("Ana Lopez");
        assertThat(activosSalon.get(0).getDetalles().get(0).getCantidadVigente()).isEqualTo(2);

        // 2. Vista Cocina - comandas activas y anulaciones (fuera de transacción)
        pedidoService.anularDetalleParcial(activosSalon.get(0).getDetalles().get(0).getIdDetallePedido(), 1, "Prueba lazy", user.getIdUsuario());

        List<Pedido> comandasCocina = cocinaService.listarComandasActivas();
        assertThat(comandasCocina).isNotEmpty();
        assertThat(comandasCocina.get(0).getDetalles().get(0).getCantidadVigente()).isEqualTo(1);

        List<Anulacion> anulaciones = cocinaService.listarAnulacionesRecientes();
        assertThat(anulaciones).isNotEmpty();
        assertThat(anulaciones.get(0).getMesero().getNombreCompleto()).isEqualTo("Ana Lopez");
        assertThat(anulaciones.get(0).getDetallePedido().getPlato().getNombre()).isEqualTo("Tiradito Lazy");
        assertThat(anulaciones.get(0).getDetallePedido().getPedido().getMesa().getNumero()).isEqualTo(77);

        // 3. Vista Cocina - comandas listas (fuera de transacción)
        cocinaService.marcarListoParaServir(p.getIdPedido());
        List<Pedido> listas = cocinaService.listarComandasListas();
        assertThat(listas).isNotEmpty();
        assertThat(listas.get(0).getMesa().getNumero()).isEqualTo(77);

        // 4. Vista Caja - cuentas abiertas (fuera de transacción)
        List<Cuenta> cuentas = pagoService.listarCuentasAbiertas();
        assertThat(cuentas).isNotEmpty();
        assertThat(cuentas.get(0).getMesa().getNumero()).isEqualTo(77);

        // 5. Vista Comprobante con cliente (fuera de transacción)
        ResultadoPagoDTO res = pagoService.procesarPago(ProcesarPagoRequest.builder()
                .idCuenta(p.getCuenta().getIdCuenta())
                .metodoPago(MetodoPago.YAPE_PLIN)
                .referenciaOperacion("OP-987654")
                .nombreEmisor("Maria Quispe")
                .tipoComprobante(TipoComprobante.FACTURA)
                .tipoDocumentoCliente(TipoDocumento.RUC)
                .numeroDocumentoCliente("20123456789")
                .nombreRazonSocialCliente("Empresa Prueba SAC")
                .build(), user.getIdUsuario());

        Comprobante comp = pagoService.obtenerComprobanteConRelaciones(res.getComprobante().getIdComprobante());
        assertThat(comp.getCuenta().getMesa().getNumero()).isEqualTo(77);
        assertThat(comp.getCliente().getNombreRazonSocial()).isEqualTo("Empresa Prueba SAC");
        assertThat(comp.getNumeroCompleto()).startsWith("F001-");
    }
}
