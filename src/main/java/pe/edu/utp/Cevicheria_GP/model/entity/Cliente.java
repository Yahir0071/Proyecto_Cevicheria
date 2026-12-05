package pe.edu.utp.Cevicheria_GP.model.entity;

import jakarta.persistence.*;
import lombok.*;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoDocumento;

@Entity
@Table(
        name = "cliente",
        schema = "cevicheria",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tipo_documento", "numero_documento"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente")
    private Long idCliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 10)
    private TipoDocumento tipoDocumento;

    @Column(name = "numero_documento", nullable = false, length = 20)
    private String numeroDocumento;

    @Column(name = "nombre_razon_social", nullable = false, length = 150)
    private String nombreRazonSocial;

    @Column(name = "direccion", length = 200)
    private String direccion;

    @Column(name = "correo", length = 120)
    private String correo;

    public boolean tieneDatosParaFactura() {
        return TipoDocumento.RUC.equals(this.tipoDocumento)
                && numeroDocumento != null && numeroDocumento.trim().length() == 11
                && nombreRazonSocial != null && !nombreRazonSocial.isBlank();
    }
}
