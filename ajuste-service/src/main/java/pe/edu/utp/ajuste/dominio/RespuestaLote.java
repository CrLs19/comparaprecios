package pe.edu.utp.ajuste.dominio;

import java.util.List;

/** Resultado del ajuste de un lote, en el mismo orden de la solicitud. */
public record RespuestaLote(String referencia, int total, int ajustados, List<Resultado> resultados) {

    /** Un item ajustado (ajuste con valor, error nulo) o rechazado (ajuste nulo, error con el motivo). */
    public record Resultado(String id, AjusteTemporal ajuste, String error) {
    }
}
