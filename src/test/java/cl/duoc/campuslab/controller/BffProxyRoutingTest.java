package cl.duoc.campuslab.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import org.springframework.http.HttpMethod;

class BffProxyRoutingTest {

    @Test
    void catalogListaRecursos() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(
                "http://catalog-test:8087/api/catalog/resources"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "[{\"id\":1}]",
                        MediaType.APPLICATION_JSON));

        CatalogProxyController controller =
                new CatalogProxyController(
                        builder,
                        "http://catalog-test:8087");

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();

        mvc.perform(get("/api/catalog/resources"))
                .andExpect(status().isOk())
                .andExpect(content().json("[{\"id\":1}]"));

        server.verify();
    }

    @Test
    void catalogConsultaRecursoPorId() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(
                "http://catalog-test:8087/api/catalog/resources/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"id\":7}",
                        MediaType.APPLICATION_JSON));

        CatalogProxyController controller =
                new CatalogProxyController(
                        builder,
                        "http://catalog-test:8087");

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();

        mvc.perform(get("/api/catalog/resources/7"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"id\":7}"));

        server.verify();
    }

    @Test
    void kafkaConsumerLag() throws Exception {

        com.sun.net.httpserver.HttpServer servidor =
                com.sun.net.httpserver.HttpServer.create(
                        new java.net.InetSocketAddress("127.0.0.1", 0),
                        0
                );

        servidor.createContext(
                "/api/kafka/groups/grupo-qa/lag",
                exchange -> {
                    byte[] respuesta = "{\"lag\":0}".getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    );

                    exchange.getResponseHeaders().set(
                            "Content-Type",
                            "application/json"
                    );

                    exchange.sendResponseHeaders(
                            200,
                            respuesta.length
                    );

                    try (java.io.OutputStream salida =
                                 exchange.getResponseBody()) {
                        salida.write(respuesta);
                    }
                }
        );

        servidor.start();

        try {
            int puerto = servidor.getAddress().getPort();

            KafkaAdminController controller =
                    new KafkaAdminController(
                            RestClient.builder(),
                            "http://127.0.0.1:" + puerto,
                            ""
                    );

            MockMvc mvc = MockMvcBuilders
                    .standaloneSetup(controller)
                    .build();

            mvc.perform(
                    get("/api/kafka/groups/grupo-qa/lag")
            )
                    .andExpect(status().isOk())
                    .andExpect(content().json("{\"lag\":0}"));

        } finally {
            servidor.stop(0);
        }
    }
}
