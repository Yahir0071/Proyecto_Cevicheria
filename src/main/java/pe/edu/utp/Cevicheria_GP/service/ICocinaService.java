package pe.edu.utp.Cevicheria_GP.service;

import pe.edu.utp.Cevicheria_GP.model.entity.Anulacion;
import pe.edu.utp.Cevicheria_GP.model.entity.Pedido;

import java.util.List;

/**
 * Interfaz del servicio de Monitor de Cocina (CUS-06).
 */
public interface ICocinaService {

    List<Pedido> listarComandasActivas();

    List<Pedido> listarComandasListas();

    List<Anulacion> listarAnulacionesRecientes();

    Pedido iniciarPreparacion(Long idPedido);

    Pedido marcarListoParaServir(Long idPedido);

    Pedido marcarPorCobrar(Long idPedido);
}
