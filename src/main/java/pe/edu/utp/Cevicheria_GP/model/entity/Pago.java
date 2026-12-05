package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.MetodoPago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "pago", schema = "cevicheria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long idPago;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cuenta", nullable = false, unique = true)
    private Cuenta cuenta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cajero", nullable = false)
    private Usuario cajero;

    @Builder.Default
    @Column(name = "fecha_hora", nullable = false)
    private OffsetDateTime fechaHora = OffsetDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 15)
    private MetodoPago metodoPago;

    @Column(name = "monto_pagado", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoPagado;

    @Column(name = "monto_recibido", precision = 10, scale = 2)
    private BigDecimal montoRecibido;

    @Column(name = "referencia_operacion", length = 100)
    private String referenciaOperacion;

    @Column(name = "nombre_emisor", length = 100)
    private String nombreEmisor;

    public BigDecimal calcularVuelto() {
        if (!MetodoPago.EFECTIVO.equals(this.metodoPago) || montoRecibido == null || montoPagado == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal vuelto = montoRecibido.subtract(montoPagado);
        return vuelto.compareTo(BigDecimal.ZERO) > 0 ? vuelto : BigDecimal.ZERO;
    }
}
