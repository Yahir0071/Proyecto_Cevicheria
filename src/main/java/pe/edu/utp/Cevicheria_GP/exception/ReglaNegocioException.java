package pe.edu.utp.Cevicheria_GP.exception;

/**
 * Excepción para reglas de negocio y flujos de excepción de los casos de uso
 * (ej. CUS-04 plato agotado, CUS-08 monto insuficiente, CUS-11 pedido ya listo).
 */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
