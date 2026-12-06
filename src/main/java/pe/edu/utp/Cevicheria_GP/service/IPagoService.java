package pe.edu.utp.Cevicheria_GP.service;

import pe.edu.utp.Cevicheria_GP.dto.ProcesarPagoRequest;
import pe.edu.utp.Cevicheria_GP.dto.ResultadoPagoDTO;
import pe.edu.utp.Cevicheria_GP.dto.ResumenCuentaDTO;
import pe.edu.utp.Cevicheria_GP.model.entity.Comprobante;
import pe.edu.utp.Cevicheria_GP.model.entity.Cuenta;

import java.util.List;

/**
 * Interfaz del servicio de Caja, Cobros y Comprobantes (CUS-07, CUS-08 y CUS-09).
 */
public interface IPagoService {

    List<Cuenta> listarCuentasAbiertas();

    Comprobante obtenerComprobanteConRelaciones(Long idComprobante);

    ResumenCuentaDTO liquidarCuenta(Long idCuenta);

    ResultadoPagoDTO procesarPago(ProcesarPagoRequest request, Long idCajero);
}
