package pe.edu.utp.Cevicheria_GP.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemPedidoRequest {

    @NotNull(message = "Debe seleccionar un plato")
    private Long idPlato;

    @NotNull(message = "Debe indicar la cantidad")
    @Min(value = 1, message = "La cantidad mínima es 1")
    private Integer cantidad;

    private String indicaciones;
}
