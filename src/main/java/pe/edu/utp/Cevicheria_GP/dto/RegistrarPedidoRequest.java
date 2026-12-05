package pe.edu.utp.Cevicheria_GP.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistrarPedidoRequest {

    @NotNull(message = "Debe seleccionar una mesa")
    private Long idMesa;

    @Valid
    @NotEmpty(message = "El pedido debe contener al menos un plato")
    @Builder.Default
    private List<ItemPedidoRequest> items = new ArrayList<>();
}
