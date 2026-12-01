package pe.edu.utp.comparaprecios.negocio;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import pe.edu.utp.comparaprecios.dominio.AjusteTemporal;
import pe.edu.utp.comparaprecios.dominio.SeriesEconomicas;
import pe.edu.utp.comparaprecios.integracion.ServicioExternoException;
import pe.edu.utp.comparaprecios.integracion.bcrp.BcrpAdapter;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Ajuste dentro del mismo proceso (ajuste.modo=local). Conserva el comportamiento original
 * de la aplicacion unica y se usa en las pruebas de integracion y como contingencia.
 */
@Service
@ConditionalOnProperty(name = "ajuste.modo", havingValue = "local")
public class AjusteLocal implements ServicioAjusteTemporal {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final BcrpAdapter bcrp;
    private final CalculadoraAjuste calculadora;

    public AjusteLocal(BcrpAdapter bcrp, CalculadoraAjuste calculadora) {
        this.bcrp = bcrp;
        this.calculadora = calculadora;
    }

    @Override
    public LoteAjustado ajustarLote(List<SolicitudAjuste> solicitudes) {
        YearMonth desde = solicitudes.stream().map(SolicitudAjuste::origen).min(Comparator.naturalOrder()).orElseThrow();
        SeriesEconomicas series = bcrp.obtenerSeries(desde, YearMonth.now(LIMA));
        YearMonth referencia = series.ultimoPeriodoComun()
                .orElseThrow(() -> new ServicioExternoException(BcrpAdapter.FUENTE, "sin datos publicados en el rango", null));
        List<ResultadoAjuste> resultados = new ArrayList<>();
        for (SolicitudAjuste s : solicitudes) {
            try {
                resultados.add(new ResultadoAjuste(s.id(), calculadora.ajustar(s.monto(), s.origen(), referencia, series), null));
            } catch (IllegalArgumentException e) {
                resultados.add(new ResultadoAjuste(s.id(), null, e.getMessage()));
            }
        }
        return new LoteAjustado(referencia, resultados);
    }

    @Override
    public AjusteTemporal ajustar(BigDecimal monto, YearMonth origen, YearMonth destino) {
        YearMonth fin = Optional.ofNullable(destino).orElse(YearMonth.now(LIMA));
        SeriesEconomicas series = bcrp.obtenerSeries(origen, fin);
        YearMonth ref = destino != null ? destino
                : series.ultimoPeriodoComun().orElseThrow(() -> new IllegalArgumentException("Sin datos del BCRP"));
        return calculadora.ajustar(monto, origen, ref, series);
    }
}
