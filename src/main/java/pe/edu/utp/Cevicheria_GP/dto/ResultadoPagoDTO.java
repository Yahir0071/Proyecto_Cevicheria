package pe.edu.utp.Cevicheria_GP.dto;

import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.entity.Comprobante;
import pe.edu.utp.Cevicheria_GP.model.entity.Pago;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoPagoDTO {
    private Pago pago;
    private Comprobante comprobante;
    private BigDecimal vuelto;
}
