package pe.edu.utp.ajuste.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP del microservicio con el controlador, el servicio y los adaptadores reales; BCRP simulado. */
@SpringBootTest(properties = {"bcrp.base-url=https://bcrp.test/api", "http.reintentos=0"})
@AutoConfigureMockMvc
class AjusteApiTest {

    @Autowired MockMvc mvc;
    @Autowired RestTemplate rest;
    private MockRestServiceServer servidor;

    @BeforeEach
    void preparar() {
        servidor = MockRestServiceServer.bindTo(rest).ignoreExpectOrder(true).build();
    }

    @AfterEach
    void verificar() {
        servidor.verify();
    }

    private String fixture() throws Exception {
        try (var in = getClass().getResourceAsStream("/bcrp_ipc_tc_2024-07_2026-08.json")) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void bcrpDisponible() throws Exception {
        servidor.expect(requestTo(startsWith("https://bcrp.test/api/PN38705PM-PN01207PM/json/2024-7/")))
                .andRespond(withSuccess(fixture(), MediaType.APPLICATION_JSON));
    }

    @Test
    void estadoIndicaQueElServicioEstaLevantado() throws Exception {
        mvc.perform(get("/api/v1/estado")).andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("ajuste-service"))
                .andExpect(jsonPath("$.estado").value("UP"));
    }

    @Test
    void casoAteConservaElContratoDeLaApiUnica() throws Exception {
        bcrpDisponible();
        mvc.perform(get("/api/v1/ajustes").param("monto", "551.89").param("origen", "2024-07").param("destino", "2026-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.montoSegunIpc").value(582.36))
                .andExpect(jsonPath("$.montoSegunTipoCambio").value(499.38))
                .andExpect(jsonPath("$.diferenciaPorcentual").value(16.6));
    }

    @Test
    void loteAjustaVariosMontosConUnaSolaConsultaAlBcrp() throws Exception {
        bcrpDisponible();   // un solo expect: una segunda llamada haria fallar la prueba
        String cuerpo = """
            {"destino":"2026-06","items":[
              {"id":"ate","monto":551.89,"origen":"2024-07"},
              {"id":"otro","monto":100.00,"origen":"2024-07"}]}
            """;
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referencia").value("2026-06"))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.ajustados").value(2))
                .andExpect(jsonPath("$.resultados[0].id").value("ate"))
                .andExpect(jsonPath("$.resultados[0].ajuste.montoSegunIpc").value(582.36))
                .andExpect(jsonPath("$.resultados[0].ajuste.montoSegunTipoCambio").value(499.38));
    }

    @Test
    void loteSinDestinoUsaElUltimoMesComun() throws Exception {
        bcrpDisponible();
        String cuerpo = "{\"items\":[{\"id\":\"ate\",\"monto\":551.89,\"origen\":\"2024-07\"}]}";
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referencia").value("2026-08"));
    }

    @Test
    void unItemInvalidoNoImpideAjustarLosDemas() throws Exception {
        bcrpDisponible();
        String cuerpo = """
            {"destino":"2026-06","items":[
              {"id":"bueno","monto":551.89,"origen":"2024-07"},
              {"id":"posterior","monto":10.00,"origen":"2026-08"}]}
            """;
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.ajustados").value(1))
                .andExpect(jsonPath("$.resultados[1].ajuste").isEmpty())
                .andExpect(jsonPath("$.resultados[1].error").isNotEmpty());
    }

    @Test
    void montoInvalidoResponde400SinConsultarAlBcrp() throws Exception {
        mvc.perform(get("/api/v1/ajustes").param("monto", "0").param("origen", "2024-07"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void loteSinItemsResponde400() throws Exception {
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loteConMesInexistenteResponde400() throws Exception {
        String cuerpo = "{\"items\":[{\"id\":\"x\",\"monto\":10,\"origen\":\"2024-13\"}]}";
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void siElBcrpFallaResponde503IndicandoLaFuente() throws Exception {
        servidor.expect(requestTo(startsWith("https://bcrp.test/api/"))).andRespond(withServerError());
        mvc.perform(get("/api/v1/ajustes").param("monto", "551.89").param("origen", "2024-07").param("destino", "2026-06"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.fuente").value("BCRP"))
                .andExpect(jsonPath("$.estado").value(503));
    }

    @Test
    void loteConElBcrpCaidoResponde503() throws Exception {
        servidor.expect(requestTo(startsWith("https://bcrp.test/api/"))).andRespond(withServerError());
        String cuerpo = "{\"items\":[{\"id\":\"ate\",\"monto\":551.89,\"origen\":\"2024-07\"}]}";
        mvc.perform(post("/api/v1/ajustes/lote").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.fuente").value("BCRP"));
    }
}
