package pe.edu.utp.Cevicheria_GP.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Resumen de preliquidación de una cuenta (CUS-07: subtotal, 18% IGV, total y estado de cobro).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumenCuentaDTO {

    private Long idCuenta;
    private Long idMesa;
    private Integer numeroMesa;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private BigDecimal tasaIgv;

    @Builder.Default
    private boolean listaParaCobrar = true;
    private String motivoNoCobrable;

    @Builder.Default
    private List<LineaResumenDTO> lineas = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LineaResumenDTO {
        private Long idDetallePedido;
        private String nombrePlato;
        private Integer cantidadVigente;
        private BigDecimal precioUnitario;
        private BigDecimal importe;
    }
}
