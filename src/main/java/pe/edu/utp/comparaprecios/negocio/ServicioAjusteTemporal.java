package pe.edu.utp.comparaprecios.negocio;

import pe.edu.utp.comparaprecios.dominio.AjusteTemporal;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Puerto hacia el servicio de ajuste temporal (S3/S7/S10). Tiene dos implementaciones:
 * AjusteRemoto, que llama al microservicio ajuste-service por HTTP (modo por defecto), y
 * AjusteLocal, que ejecuta la misma logica dentro de este proceso (ajuste.modo=local).
 */
public interface ServicioAjusteTemporal {

    /** Un monto historico a expresar en moneda del ultimo mes con datos. */
    record SolicitudAjuste(String id, BigDecimal monto, YearMonth origen) {
    }

    /** Ajuste calculado, o el motivo por el que no se pudo calcular (ajuste nulo). */
    record ResultadoAjuste(String id, AjusteTemporal ajuste, String error) {
    }

    /** Resultados en el mismo orden de la solicitud y el mes de referencia utilizado. */
    record LoteAjustado(YearMonth referencia, List<ResultadoAjuste> resultados) {
    }

    /** Ajusta varios montos con una sola consulta a la fuente. Lanza ServicioExternoException si no hay datos. */
    LoteAjustado ajustarLote(List<SolicitudAjuste> solicitudes);

    /** Ajusta un monto entre dos meses; sin destino se usa el ultimo mes comun publicado. */
    AjusteTemporal ajustar(BigDecimal monto, YearMonth origen, YearMonth destino);
}
