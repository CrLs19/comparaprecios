package pe.edu.utp.comparaprecios.integracion.ajuste;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import pe.edu.utp.comparaprecios.dominio.AjusteTemporal;
import pe.edu.utp.comparaprecios.integracion.ServicioExternoException;
import pe.edu.utp.comparaprecios.negocio.ServicioAjusteTemporal.LoteAjustado;
import pe.edu.utp.comparaprecios.negocio.ServicioAjusteTemporal.SolicitudAjuste;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Cliente del microservicio de ajuste, con el servicio simulado (no necesita red ni el puerto 8081). */
class AjusteRemotoTest {

    private static final String BASE = "http://ajuste.test";
    private static final String AJUSTE_ATE = """
        {"montoOriginal":551.89,"periodoOrigen":"2024-07","periodoDestino":"2026-06",
         "factorIpc":1.055225,"factorTipoCambio":0.904840,
         "montoSegunIpc":582.36,"montoSegunTipoCambio":499.38,"minimo":499.38,"maximo":582.36,
         "diferencia":82.98,"diferenciaPorcentual":16.6}""";

    private MockRestServiceServer servidor;
    private AjusteRemoto cliente;

    @BeforeEach
    void preparar() {
        RestTemplate rest = new RestTemplate();
        servidor = MockRestServiceServer.bindTo(rest).build();
        cliente = new AjusteRemoto(rest, new ObjectMapper().findAndRegisterModules(), BASE + "/");
    }

    @AfterEach
    void verificar() {
        servidor.verify();
    }

    @Test
    void loteEnviaTodosLosMontosEnUnaSolaLlamadaYLeeLosResultados() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes/lote"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"origen\":\"2024-07\"")))
                .andRespond(withSuccess("""
                    {"referencia":"2026-06","total":2,"ajustados":1,"resultados":[
                      {"id":"ate","ajuste":%s,"error":null},
                      {"id":"otro","ajuste":null,"error":"El BCRP no publica IPC para 2030-01"}]}
                    """.formatted(AJUSTE_ATE), MediaType.APPLICATION_JSON));

        LoteAjustado lote = cliente.ajustarLote(List.of(
                new SolicitudAjuste("ate", new BigDecimal("551.89"), YearMonth.of(2024, 7)),
                new SolicitudAjuste("otro", new BigDecimal("10.00"), YearMonth.of(2030, 1))));

        assertEquals(YearMonth.of(2026, 6), lote.referencia());
        assertEquals(2, lote.resultados().size());
        assertEquals(new BigDecimal("582.36"), lote.resultados().get(0).ajuste().montoSegunIpc());
        assertEquals(new BigDecimal("499.38"), lote.resultados().get(0).ajuste().montoSegunTipoCambio());
        assertNull(lote.resultados().get(1).ajuste());
        assertNotNull(lote.resultados().get(1).error());
    }

    @Test
    void siElServicioDevuelve503PorElBcrpConservaLaFuente() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes/lote")).andRespond(withStatus(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_JSON)
                .body("{\"estado\":503,\"fuente\":\"BCRP\",\"mensaje\":\"El servicio de BCRP no esta disponible\"}"));
        var e = assertThrows(ServicioExternoException.class,
                () -> cliente.ajustarLote(List.of(new SolicitudAjuste("x", BigDecimal.TEN, YearMonth.of(2024, 7)))));
        assertEquals("BCRP", e.getFuente());
    }

    @Test
    void siElServicioNoRespondeSeInformaComoFuenteAjuste() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes/lote")).andRespond(request -> {
            throw new IOException("Connection refused");
        });
        var e = assertThrows(ServicioExternoException.class,
                () -> cliente.ajustarLote(List.of(new SolicitudAjuste("x", BigDecimal.TEN, YearMonth.of(2024, 7)))));
        assertEquals(AjusteRemoto.FUENTE, e.getFuente());
    }

    @Test
    void unErrorInternoDelServicioNoSeDisfrazaDeDatoDelUsuario() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes/lote")).andRespond(withServerError());
        var e = assertThrows(ServicioExternoException.class,
                () -> cliente.ajustarLote(List.of(new SolicitudAjuste("x", BigDecimal.TEN, YearMonth.of(2024, 7)))));
        assertEquals(AjusteRemoto.FUENTE, e.getFuente());
    }

    @Test
    void ajustarUnMontoUsaElContratoGetDelServicio() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes?monto=551.89&origen=2024-07&destino=2026-06"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(AJUSTE_ATE, MediaType.APPLICATION_JSON));
        AjusteTemporal a = cliente.ajustar(new BigDecimal("551.89"), YearMonth.of(2024, 7), YearMonth.of(2026, 6));
        assertEquals(new BigDecimal("582.36"), a.montoSegunIpc());
        assertEquals(YearMonth.of(2026, 6), a.periodoDestino());
    }

    @Test
    void unDatoInvalidoDelUsuarioSePropagaComoPeticionInvalida() {
        servidor.expect(requestTo(BASE + "/api/v1/ajustes?monto=551.89&origen=2024-07"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"estado\":400,\"fuente\":\"API\",\"mensaje\":\"El BCRP no publica IPC para 2024-07\"}"));
        var e = assertThrows(IllegalArgumentException.class,
                () -> cliente.ajustar(new BigDecimal("551.89"), YearMonth.of(2024, 7), null));
        assertEquals("El BCRP no publica IPC para 2024-07", e.getMessage());
    }
}
