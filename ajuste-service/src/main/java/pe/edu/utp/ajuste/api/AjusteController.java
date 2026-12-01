package pe.edu.utp.ajuste.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.ajuste.dominio.AjusteTemporal;
import pe.edu.utp.ajuste.dominio.RespuestaLote;
import pe.edu.utp.ajuste.dominio.SolicitudLote;
import pe.edu.utp.ajuste.negocio.ServicioAjuste;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/** Contrato publico del microservicio de ajuste temporal. */
@Validated
@RestController
@RequestMapping("/api/v1")
public class AjusteController {

    private final ServicioAjuste servicio;

    public AjusteController(ServicioAjuste servicio) {
        this.servicio = servicio;
    }

    /** GET /api/v1/ajustes?monto=551.89&origen=2024-07&destino=2026-06 (mismo contrato que tenia la API unica). */
    @GetMapping("/ajustes")
    public AjusteTemporal ajustar(
            @RequestParam @DecimalMin("0.01") BigDecimal monto,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth origen,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth destino) {
        return servicio.ajustar(monto, origen, destino);
    }

    /** POST /api/v1/ajustes/lote: varios montos con una sola consulta al BCRP. */
    @PostMapping("/ajustes/lote")
    public RespuestaLote ajustarLote(@Valid @RequestBody SolicitudLote solicitud) {
        return servicio.ajustarLote(solicitud);
    }

    /** GET /api/v1/estado: comprobacion de que el servicio esta levantado. */
    @GetMapping("/estado")
    public Map<String, String> estado() {
        Map<String, String> r = new LinkedHashMap<>();
        r.put("servicio", "ajuste-service");
        r.put("version", "0.1.0");
        r.put("estado", "UP");
        return r;
    }
}
