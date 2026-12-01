package pe.edu.utp.ajuste.negocio;

import org.springframework.stereotype.Service;
import pe.edu.utp.ajuste.dominio.AjusteTemporal;
import pe.edu.utp.ajuste.dominio.RespuestaLote;
import pe.edu.utp.ajuste.dominio.SeriesEconomicas;
import pe.edu.utp.ajuste.dominio.SolicitudLote;
import pe.edu.utp.ajuste.integracion.ServicioExternoException;
import pe.edu.utp.ajuste.integracion.bcrp.BcrpAdapter;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Caso de uso unico del microservicio: obtener las series del BCRP (S10) y aplicar
 * las formulas de ajuste (S7). Es la logica que antes ejecutaba OrquestadorConsulta.
 */
@Service
public class ServicioAjuste {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final BcrpAdapter bcrp;
    private final CalculadoraAjuste calculadora;

    public ServicioAjuste(BcrpAdapter bcrp, CalculadoraAjuste calculadora) {
        this.bcrp = bcrp;
        this.calculadora = calculadora;
    }

    /** Ajuste de un monto entre dos meses. Sin destino se usa el ultimo mes comun publicado. */
    public AjusteTemporal ajustar(BigDecimal monto, YearMonth origen, YearMonth destino) {
        YearMonth fin = Optional.ofNullable(destino).orElse(YearMonth.now(LIMA));
        if (fin.isBefore(origen)) {
            throw new IllegalArgumentException("El periodo de destino no puede ser anterior al de origen");
        }
        SeriesEconomicas series = bcrp.obtenerSeries(origen, fin);
        YearMonth ref = destino != null ? destino
                : series.ultimoPeriodoComun().orElseThrow(() -> new IllegalArgumentException("Sin datos del BCRP"));
        return calculadora.ajustar(monto, origen, ref, series);
    }

    /** Ajusta varios montos con UNA sola consulta al BCRP que cubre todo el rango. */
    public RespuestaLote ajustarLote(SolicitudLote solicitud) {
        YearMonth destino = parsear(solicitud.destino());
        List<YearMonth> origenes = solicitud.items().stream().map(i -> parsear(i.origen())).toList();

        YearMonth desde = origenes.stream().min(Comparator.naturalOrder()).orElseThrow();
        YearMonth fin = destino != null ? destino : YearMonth.now(LIMA);

        if (destino == null && desde.isAfter(fin)) {
            throw new IllegalArgumentException("El periodo de origen no puede ser posterior al mes actual");
        }

        // Solo se consulta al BCRP si al menos un item tiene un origen valido para el rango pedido
        boolean hayRango = !desde.isAfter(fin);
        SeriesEconomicas series = hayRango ? bcrp.obtenerSeries(desde, fin) : new SeriesEconomicas();
        YearMonth referencia = destino != null ? destino
                : series.ultimoPeriodoComun().orElseThrow(
                        () -> new ServicioExternoException(BcrpAdapter.FUENTE, "sin datos publicados en el rango", null));

        List<RespuestaLote.Resultado> resultados = new ArrayList<>();
        int ajustados = 0;
        for (int i = 0; i < solicitud.items().size(); i++) {
            SolicitudLote.Item item = solicitud.items().get(i);
            YearMonth origen = origenes.get(i);
            try {
                if (referencia.isBefore(origen)) {
                    throw new IllegalArgumentException("El periodo de destino no puede ser anterior al de origen");
                }
                resultados.add(new RespuestaLote.Resultado(item.id(),
                        calculadora.ajustar(item.monto(), origen, referencia, series), null));
                ajustados++;
            } catch (IllegalArgumentException e) {
                resultados.add(new RespuestaLote.Resultado(item.id(), null, e.getMessage()));
            }
        }
        return new RespuestaLote(referencia.toString(), resultados.size(), ajustados, resultados);
    }

    private static YearMonth parsear(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return YearMonth.parse(texto);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Periodo no valido (se espera aaaa-mm): " + texto);
        }
    }
}
