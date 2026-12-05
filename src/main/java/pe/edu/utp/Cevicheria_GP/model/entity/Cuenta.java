package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoCuenta;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cuenta", schema = "cevicheria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cuenta")
    private Long idCuenta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_mesa", nullable = false)
    private Mesa mesa;

    @Builder.Default
    @Column(name = "fecha_hora_apertura", nullable = false)
    private OffsetDateTime fechaHoraApertura = OffsetDateTime.now();

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 15)
    private EstadoCuenta estado = EstadoCuenta.ABIERTA;

    @Builder.Default
    @Column(name = "tasa_igv", nullable = false, precision = 5, scale = 4)
    private BigDecimal tasaIgv = new BigDecimal("0.1800");

    @Builder.Default
    @OneToMany(mappedBy = "cuenta", fetch = FetchType.LAZY)
    private List<Pedido> pedidos = new ArrayList<>();

    @OneToOne(mappedBy = "cuenta", fetch = FetchType.LAZY)
    private Pago pago;

    @OneToOne(mappedBy = "cuenta", fetch = FetchType.LAZY)
    private Comprobante comprobante;
}
