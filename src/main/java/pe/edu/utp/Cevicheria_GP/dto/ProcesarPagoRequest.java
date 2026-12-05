package pe.edu.utp.Cevicheria_GP.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.MetodoPago;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoComprobante;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoDocumento;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcesarPagoRequest {

    @NotNull(message = "Debe indicar la cuenta a cobrar")
    private Long idCuenta;

    @NotNull(message = "Debe seleccionar un método de pago")
    private MetodoPago metodoPago;

    // Para EFECTIVO
    private BigDecimal montoRecibido;

    // Para TARJETA_POS (referencia/lote) o YAPE_PLIN (nro operación)
    private String referenciaOperacion;

    // Para YAPE_PLIN
    private String nombreEmisor;

    // Para emisión de comprobante (CUS-09)
    @Builder.Default
    private TipoComprobante tipoComprobante = TipoComprobante.BOLETA;

    // Datos opcionales del cliente (obligatorios si tipoComprobante == FACTURA)
    private TipoDocumento tipoDocumentoCliente;
    private String numeroDocumentoCliente;
    private String nombreRazonSocialCliente;
    private String direccionCliente;
    private String correoCliente;
}
