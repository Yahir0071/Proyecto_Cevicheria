package pe.edu.utp.Cevicheria_GP;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pe.edu.utp.Cevicheria_GP.config.SessionConstants;
import pe.edu.utp.Cevicheria_GP.dto.ItemPedidoRequest;
import pe.edu.utp.Cevicheria_GP.dto.RegistrarPedidoRequest;
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoMesa;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPedido;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPreparacion;

import static java.nio.charset.StandardCharsets.UTF_8;
import pe.edu.utp.Cevicheria_GP.repository.*;
import pe.edu.utp.Cevicheria_GP.service.IPedidoService;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class VistasAngelloTests {
    @Autowired private WebApplicationContext context;
    @Autowired private IPedidoService pedidos;
    @Autowired private RolRepository roles;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private MesaRepository mesas;
    @Autowired private CategoriaRepository categorias;
    @Autowired private PlatoRepository platos;
    @Autowired private PedidoRepository pedidosRepo;
    private MockMvc mvc;
    private Usuario mesero;
    private Mesa mesa;
    private Plato plato;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mesero = usuario("MESERO");
        mesa = mesas.save(Mesa.builder().numero(31).capacidad((short) 4).estado(EstadoMesa.DISPONIBLE).build());
        var categoria = categorias.save(Categoria.builder().nombre("Ceviches").activo(true).build());
        plato = platos.save(Plato.builder().categoria(categoria).nombre("Ceviche Clásico")
                .precioActual(new BigDecimal("35.40")).disponible(true).activo(true).build());
    }

    @Test
    void muestraComandaYCambiaSuEstadoDesdeCocina() throws Exception {
        var sesion = sesion("COCINERO");
        var pedido = comanda();
        // Salón envía directamente a preparación; seed a pending order to exercise both actions.
        pedido.setEstado(EstadoPedido.PENDIENTE);
        pedido.getDetalles().forEach(linea -> linea.setEstadoPreparacion(EstadoPreparacion.PENDIENTE));
        pedidosRepo.saveAndFlush(pedido);
        String iniciar = "/cocina/comandas/" + pedido.getIdPedido() + "/iniciar";
        String listo = "/cocina/comandas/" + pedido.getIdPedido() + "/listo";
        var html = mvc.perform(get("/cocina").session(sesion)).andExpect(status().isOk()).andReturn().getResponse();
        assertThat(html.getContentAsString(UTF_8)).contains(pedido.getNumeroPedido(), "Sin ají", iniciar).doesNotContain(listo);
        mvc.perform(post(iniciar).session(sesion)).andExpect(redirectedUrl("/cocina"));
        assertThat(mvc.perform(get("/cocina").session(sesion)).andReturn().getResponse().getContentAsString())
                .contains("En preparación", listo);
        mvc.perform(post(listo).session(sesion)).andExpect(redirectedUrl("/cocina"));
        assertThat(mvc.perform(get("/cocina").session(sesion)).andReturn().getResponse().getContentAsString())
                .contains("Listo para servir", pedido.getNumeroPedido()).doesNotContain(listo);
    }

    @Test
    void cobraEnEfectivoYMuestraElVueltoEnLaBoleta() throws Exception {
        var cajero = sesion("CAJERO");
        var cocinero = sesion("COCINERO");
        var pedido = comanda();
        mvc.perform(post("/cocina/comandas/{id}/listo", pedido.getIdPedido()).session(cocinero)).andExpect(status().is3xxRedirection());
        String idCuenta = pedido.getCuenta().getIdCuenta().toString();
        assertThat(mvc.perform(get("/caja").param("idCuenta", idCuenta).session(cajero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .contains("60.00", "10.80", "70.80", "name=\"montoRecibido\"");
        var cobro = mvc.perform(post("/pagos/procesar").session(cajero).param("idCuenta", idCuenta)
                        .param("metodoPago", "EFECTIVO").param("montoRecibido", "100.00").param("tipoComprobante", "BOLETA"))
                .andExpect(status().is3xxRedirection()).andReturn();
        String recibo = cobro.getResponse().getRedirectedUrl();
        assertThat(recibo).startsWith("/pagos/comprobante/");
        assertThat(mvc.perform(get(recibo).session(cajero)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8))
                .contains("Vuelto: S/ 29.20", "B001-", "Ceviche Clásico", "70.80");
    }

    @Test
    void actualizaPrecioYDisponibilidadDesdeCarta() throws Exception {
        var admin = sesion("ADMINISTRADOR");
        String idPlato = plato.getIdPlato().toString();
        assertThat(mvc.perform(get("/admin/carta").session(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).contains("35.40", "/admin/carta/platos/guardar");
        mvc.perform(post("/admin/carta/platos/guardar").session(admin).param("idPlato", idPlato)
                        .param("idCategoria", plato.getCategoria().getIdCategoria().toString())
                        .param("nombre", "Ceviche Especial").param("precioActual", "39.90")
                        .param("activo", "true").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/carta"));
        mvc.perform(post("/admin/carta/platos/{id}/disponibilidad", idPlato).session(admin).param("disponible", "false"))
                .andExpect(redirectedUrl("/admin/carta"));
        assertThat(mvc.perform(get("/admin/carta").session(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).contains("Ceviche Especial", "39.90", "Agotado");
    }

    @Test
    void rechazaPrecioFueraDelRangoSinCambiarElPlato() throws Exception {
        var admin = sesion("ADMINISTRADOR");
        mvc.perform(post("/admin/carta/platos/guardar").session(admin)
                        .param("idPlato", plato.getIdPlato().toString())
                        .param("idCategoria", plato.getCategoria().getIdCategoria().toString())
                        .param("nombre", "No debe guardarse").param("precioActual", "100000000.00"))
                .andExpect(redirectedUrl("/admin/carta"))
                .andExpect(flash().attribute("mensajeError", "El precio del plato no puede superar S/ 99999999.99."));
        assertThat(mvc.perform(get("/admin/carta").session(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8))
                .contains("Ceviche Clásico", "35.40").doesNotContain("No debe guardarse");
    }

    private Pedido comanda() {
        return pedidos.registrarComanda(RegistrarPedidoRequest.builder().idMesa(mesa.getIdMesa())
                .items(List.of(ItemPedidoRequest.builder().idPlato(plato.getIdPlato()).cantidad(2)
                        .indicaciones("Sin ají").build())).build(), mesero.getIdUsuario());
    }

    private Usuario usuario(String rol) {
        return usuarios.save(Usuario.builder().rol(roles.save(Rol.builder().nombre(rol).build()))
                .nombres("Personal").apellidos("Pruebas").nombreUsuario("prueba_" + rol.toLowerCase(java.util.Locale.ROOT))
                .claveHash("not-used-by-session-fixture").activo(true).build());
    }

    private MockHttpSession sesion(String rol) {
        var sesion = new MockHttpSession();
        sesion.setAttribute(SessionConstants.USUARIO_ID, usuario(rol).getIdUsuario());
        sesion.setAttribute(SessionConstants.USUARIO_ROL, rol);
        sesion.setAttribute(SessionConstants.USUARIO_NOMBRE, "Personal de prueba");
        return sesion;
    }
}
