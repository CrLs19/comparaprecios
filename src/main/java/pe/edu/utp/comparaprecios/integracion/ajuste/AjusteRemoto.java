package pe.edu.utp.comparaprecios.integracion.ajuste;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import pe.edu.utp.comparaprecios.dominio.AjusteTemporal;
import pe.edu.utp.comparaprecios.integracion.ServicioExternoException;
import pe.edu.utp.comparaprecios.negocio.ServicioAjusteTemporal;

import java.math.BigDecimal;
import java.net.URI;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP del microservicio ajuste-service (modo por defecto, ajuste.modo=remoto).
 * Si el servicio no responde lanza ServicioExternoException con fuente "AJUSTE"; si responde
 * 503 por una caida del BCRP conserva la fuente "BCRP". El orquestador trata ambos casos igual:
 * devuelve los precios originales con una advertencia.
 */
@Service
@ConditionalOnProperty(name = "ajuste.modo", havingValue = "remoto", matchIfMissing = true)
public class AjusteRemoto implements ServicioAjusteTemporal {

    public static final String FUENTE = "AJUSTE";

    private final RestTemplate rest;
    private final ObjectMapper mapper;
    private final String baseUrl;

    @Autowired
    public AjusteRemoto(ObjectMapper mapper,
                        @Value("${ajuste.url}") String baseUrl,
                        @Value("${ajuste.connect-timeout:3000}") int connectTimeout,
                        @Value("${ajuste.read-timeout:60000}") int readTimeout) {
        this(crearRestTemplate(connectTimeout, readTimeout), mapper, baseUrl);
    }

    /** Para pruebas: permite inyectar un RestTemplate simulado. */
    AjusteRemoto(RestTemplate rest, ObjectMapper mapper, String baseUrl) {
        this.rest = rest;
        this.mapper = mapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    // El plazo de lectura es mayor que el de las fuentes porque el servicio puede reintentar al BCRP.
    // No es un bean: asi no compite con el RestTemplate usado para llamar a la OECE.
    private static RestTemplate crearRestTemplate(int connectTimeout, int readTimeout) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(connectTimeout);
        f.setReadTimeout(readTimeout);
        return new RestTemplate(f);
    }

    @Override
    public LoteAjustado ajustarLote(List<SolicitudAjuste> solicitudes) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (SolicitudAjuste s : solicitudes) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", s.id());
            item.put("monto", s.monto());
            item.put("origen", s.origen().toString());
            items.add(item);
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("items", items);

        try {
            JsonNode respuesta = llamar(URI.create(baseUrl + "/api/v1/ajustes/lote"), HttpMethod.POST,
                    mapper.writeValueAsString(cuerpo), false);
            List<ResultadoAjuste> resultados = new ArrayList<>();
            for (JsonNode r : respuesta.path("resultados")) {
                AjusteTemporal ajuste = r.hasNonNull("ajuste") ? mapper.treeToValue(r.get("ajuste"), AjusteTemporal.class) : null;
                String error = r.hasNonNull("error") ? r.get("error").asText() : null;
                resultados.add(new ResultadoAjuste(r.path("id").asText(), ajuste, error));
            }
            if (resultados.size() != solicitudes.size()) {
                throw new ServicioExternoException(FUENTE, "El servicio de ajuste devolvio una cantidad inesperada de resultados", null);
            }
            return new LoteAjustado(YearMonth.parse(respuesta.path("referencia").asText()), resultados);
        } catch (JsonProcessingException | java.time.format.DateTimeParseException e) {
            throw new ServicioExternoException(FUENTE, "Respuesta no valida del servicio de ajuste", e);
        }
    }

    @Override
    public AjusteTemporal ajustar(BigDecimal monto, YearMonth origen, YearMonth destino) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(baseUrl + "/api/v1/ajustes")
                .queryParam("monto", monto.toPlainString())
                .queryParam("origen", origen.toString());
        if (destino != null) {
            uri.queryParam("destino", destino.toString());
        }
        JsonNode respuesta = llamar(uri.build().toUri(), HttpMethod.GET, null, true);
        try {
            return mapper.treeToValue(respuesta, AjusteTemporal.class);
        } catch (JsonProcessingException e) {
            throw new ServicioExternoException(FUENTE, "Respuesta no valida del servicio de ajuste", e);
        }
    }

    /** propagar4xx: en el GET un 400 se debe a datos del usuario y se devuelve como 400; en el lote seria un error nuestro. */
    private JsonNode llamar(URI uri, HttpMethod metodo, String cuerpoJson, boolean propagar4xx) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.APPLICATION_JSON);
        cabeceras.setAccept(List.of(MediaType.APPLICATION_JSON));
        try {
            String texto = rest.exchange(uri, metodo, new HttpEntity<>(cuerpoJson, cabeceras), String.class).getBody();
            return mapper.readTree(texto);
        } catch (HttpStatusCodeException e) {
            JsonNode error = leer(e.getResponseBodyAsString());
            String mensaje = error.path("mensaje").asText("Respuesta " + e.getStatusCode().value());
            if (propagar4xx && e.getStatusCode().is4xxClientError()) {
                throw new IllegalArgumentException(mensaje);
            }
            String fuente = error.path("fuente").asText("");
            throw new ServicioExternoException(fuente.isBlank() || "API".equals(fuente) ? FUENTE : fuente, mensaje, e);
        } catch (ResourceAccessException e) {
            throw new ServicioExternoException(FUENTE, "El servicio de ajuste no responde (" + baseUrl + ")", e);
        } catch (RestClientException | JsonProcessingException e) {
            throw new ServicioExternoException(FUENTE, "Fallo al invocar el servicio de ajuste", e);
        }
    }

    private JsonNode leer(String texto) {
        try {
            return mapper.readTree(texto == null || texto.isBlank() ? "{}" : texto);
        } catch (JsonProcessingException e) {
            return mapper.createObjectNode();
        }
    }
}
