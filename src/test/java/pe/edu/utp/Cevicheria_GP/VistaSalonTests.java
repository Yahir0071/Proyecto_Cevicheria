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
import pe.edu.utp.Cevicheria_GP.model.entity.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoMesa;
import pe.edu.utp.Cevicheria_GP.repository.*;

import java.math.BigDecimal;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class VistaSalonTests {

    @Autowired private WebApplicationContext context;
    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MesaRepository mesaRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private PlatoRepository platoRepository;
    @Autowired private PedidoRepository pedidoRepository;

    private MockMvc mvc;
    private MockHttpSession sesionMesero;
    private Mesa mesa;
    private Plato plato;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        Rol rol = rolRepository.save(Rol.builder().nombre("MESERO_SALON").build());
        Usuario mesero = usuarioRepository.save(Usuario.builder()
                .rol(rol)
                .nombres("Carlos")
                .apellidos("Mendoza")
                .nombreUsuario("mesero_salon")
                .claveHash("hash")
                .activo(true)
                .build());

        sesionMesero = new MockHttpSession();
        sesionMesero.setAttribute(SessionConstants.USUARIO_ID, mesero.getIdUsuario());
        sesionMesero.setAttribute(SessionConstants.USUARIO_ROL, "MESERO");
        sesionMesero.setAttribute(SessionConstants.USUARIO_NOMBRE, mesero.getNombreCompleto());

        mesa = mesaRepository.save(Mesa.builder().numero(12).capacidad((short) 4).estado(EstadoMesa.DISPONIBLE).build());
        Categoria cat = categoriaRepository.save(Categoria.builder().nombre("Ceviches Salón").activo(true).build());
        plato = platoRepository.save(Plato.builder()
                .categoria(cat)
                .nombre("Ceviche Clásico de Pescado")
                .precioActual(new BigDecimal("32.00"))
                .disponible(true)
                .activo(true)
                .build());
    }

    @Test
    void renderizaLoginYSalonConBarraAccesibilidadRsu() throws Exception {
        String loginHtml = mvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8);
        assertThat(loginHtml).contains("a11y-contrast", "a11y-inc", "a11y-dec", "Alto contraste");

        String salonHtml = mvc.perform(get("/salon").session(sesionMesero))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8);
        assertThat(salonHtml).contains("Mapa de mesas", "Mesa 12", "a11y-contrast", "Carlos Mendoza");
    }

    @Test
    void flujoCompletoSalonAbrirRegistrarYAnularComanda() throws Exception {
        String idMesa = mesa.getIdMesa().toString();

        mvc.perform(post("/salon/mesa/{id}/abrir", idMesa).session(sesionMesero))
                .andExpect(redirectedUrl("/salon?idMesa=" + idMesa));

        mvc.perform(post("/pedidos/registrar").session(sesionMesero)
                        .param("idMesa", idMesa)
                        .param("items[0].idPlato", plato.getIdPlato().toString())
                        .param("items[0].cantidad", "2")
                        .param("items[0].indicaciones", "Sin culantro"))
                .andExpect(redirectedUrl("/salon?idMesa=" + idMesa))
                .andExpect(flash().attributeExists("mensajeExito"));

        String htmlConPedido = mvc.perform(get("/salon").param("idMesa", idMesa).session(sesionMesero))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(UTF_8);
        assertThat(htmlConPedido).contains("PED-", "Sin culantro", "Ceviche Clásico de Pescado");

        Pedido guardado = pedidoRepository.findAll().stream()
                .filter(p -> p.getMesa().getIdMesa().equals(mesa.getIdMesa()))
                .findFirst().orElseThrow();

        mvc.perform(post("/pedidos/{id}/anular", guardado.getIdPedido()).session(sesionMesero)
                        .param("idMesa", idMesa)
                        .param("motivoTipo", "Desistimiento del cliente")
                        .param("justificacion", "El cliente cambió de opinión"))
                .andExpect(redirectedUrl("/salon?idMesa=" + idMesa))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertThat(mesaRepository.findById(mesa.getIdMesa()).orElseThrow().getEstado())
                .isEqualTo(EstadoMesa.DISPONIBLE);
    }
}
