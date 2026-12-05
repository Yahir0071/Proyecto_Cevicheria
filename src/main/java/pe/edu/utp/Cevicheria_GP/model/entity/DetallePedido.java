package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoPreparacion;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "detalle_pedido", schema = "cevicheria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_pedido")
    private Long idDetallePedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_plato", nullable = false)
    private Plato plato;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "indicaciones", columnDefinition = "TEXT")
    private String indicaciones;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_preparacion", nullable = false, length = 20)
    private EstadoPreparacion estadoPreparacion = EstadoPreparacion.PENDIENTE;

    @Builder.Default
    @OneToMany(mappedBy = "detallePedido", fetch = FetchType.LAZY)
    private List<Anulacion> anulaciones = new ArrayList<>();

    public int getCantidadAnulada() {
        if (anulaciones == null || anulaciones.isEmpty()) {
            return 0;
        }
        return anulaciones.stream()
                .mapToInt(a -> a.getCantidad() != null ? a.getCantidad() : 0)
                .sum();
    }

    public int getCantidadVigente() {
        if (EstadoPreparacion.ANULADO.equals(this.estadoPreparacion)) {
            return 0;
        }
        int base = this.cantidad != null ? this.cantidad : 0;
        return Math.max(0, base - getCantidadAnulada());
    }

    public BigDecimal getImporteVigente() {
        if (precioUnitario == null) {
            return BigDecimal.ZERO;
        }
        return precioUnitario.multiply(BigDecimal.valueOf(getCantidadVigente()));
    }
}
