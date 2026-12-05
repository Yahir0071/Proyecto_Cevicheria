package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoMesa;

@Entity
@Table(name = "mesa", schema = "cevicheria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mesa")
    private Long idMesa;

    @Column(name = "numero", nullable = false, unique = true)
    private Integer numero;

    @Column(name = "capacidad", nullable = false)
    private Short capacidad;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoMesa estado = EstadoMesa.DISPONIBLE;

    public boolean estaDisponible() {
        return EstadoMesa.DISPONIBLE.equals(this.estado);
    }
}
