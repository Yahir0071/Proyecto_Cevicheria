package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoEmision;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoComprobante;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "comprobante",
        schema = "cevicheria",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tipo", "serie", "correlativo"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comprobante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_comprobante")
    private Long idComprobante;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cuenta", nullable = false, unique = true)
    private Cuenta cuenta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoComprobante tipo;

    @Column(name = "serie", nullable = false, length = 10)
    private String serie;

    @Column(name = "correlativo", nullable = false)
    private Integer correlativo;

    @Builder.Default
    @Column(name = "fecha_hora_emision", nullable = false)
    private OffsetDateTime fechaHoraEmision = OffsetDateTime.now();

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "igv", nullable = false, precision = 10, scale = 2)
    private BigDecimal igv;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_emision", nullable = false, length = 15)
    private EstadoEmision estadoEmision = EstadoEmision.EMITIDO;

    public String getNumeroCompleto() {
        return String.format("%s-%08d", serie, correlativo != null ? correlativo : 0);
    }
}
