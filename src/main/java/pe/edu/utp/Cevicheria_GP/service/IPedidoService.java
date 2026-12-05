package pe.edu.utp.Cevicheria_GP.service;

import pe.edu.utp.Cevicheria_GP.dto.RegistrarPedidoRequest;
import pe.edu.utp.Cevicheria_GP.model.entity.Anulacion;
import pe.edu.utp.Cevicheria_GP.model.entity.Mesa;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;

import java.util.List;

/**
 * Interfaz IPedidoService (Diagrama de Estructura Compuesta 3.8.2).
 * Agrupa CUS-02, CUS-03, CUS-04, CUS-05 y CUS-11.
 */
public interface IPedidoService {

    List<Mesa> listarMesas();

    Mesa abrirMesa(Long idMesa);

    Mesa liberarMesaSiVacia(Long idMesa);

    Pedido registrarComanda(RegistrarPedidoRequest request, Long idMesero);

    List<Pedido> listarPedidosActivosDeMesa(Long idMesa);

    Pedido marcarPorCobrar(Long idPedido);

    Pedido anularPedidoTotal(Long idPedido, String motivo, Long idMesero);

    Anulacion anularDetalleParcial(Long idDetallePedido, int cantidadAnular, String motivo, Long idMesero);
}
