package pe.edu.utp.ajuste.dominio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Varios montos que se ajustan con una sola consulta al BCRP.
 * destino es opcional (aaaa-mm); si falta se usa el ultimo mes con IPC y tipo de cambio publicados.
 */
public record SolicitudLote(
        @NotEmpty @Size(max = 200) List<@Valid @NotNull Item> items,
        @Pattern(regexp = "\\d{4}-\\d{2}") String destino) {

    public record Item(
            @NotBlank @Size(max = 100) String id,
            @NotNull @DecimalMin("0.01") BigDecimal monto,
            @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}") String origen) {
    }
}
