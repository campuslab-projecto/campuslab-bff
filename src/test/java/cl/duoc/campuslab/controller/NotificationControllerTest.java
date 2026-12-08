package cl.duoc.campuslab.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NotificationControllerTest {

    private static final String BASE_URL = "http://localhost:8083";
    private static final String HISTORY_URL =
            BASE_URL + "/api/notify/history";

    @Test
    void returns502WhenNotificationServiceIsUnavailable() {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        NotificationController controller =
                new NotificationController(builder, BASE_URL);

        server.expect(requestTo(HISTORY_URL))
                .andRespond(withException(
                        new IOException("Conexion rechazada - error simulado")
                ));

        ResponseEntity<?> response = controller.getHistory();

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());

        assertEquals(
                "{\"error\":\"Servicio de notificaciones no disponible\"}",
                response.getBody()
        );

        server.verify();
    }

    @Test
    void returnsHistoryWhenNotificationServiceResponds200() {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        NotificationController controller =
                new NotificationController(builder, BASE_URL);

        String json = "[{\"consumer\":\"EMAIL\",\"result\":\"ACK\"}]";

        server.expect(requestTo(HISTORY_URL))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        ResponseEntity<?> response = controller.getHistory();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(json, response.getBody());
        assertEquals(MediaType.APPLICATION_JSON,
                response.getHeaders().getContentType());

        server.verify();
    }

    @Test
    void returns500WhenNotificationServiceResponds500() {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        NotificationController controller =
                new NotificationController(builder, BASE_URL);

        server.expect(requestTo(HISTORY_URL))
                .andRespond(withServerError());

        ResponseEntity<?> response = controller.getHistory();

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertEquals(
                "{\"error\":\"No se pudo consultar el historial de notificaciones\"}",
                response.getBody()
        );

        server.verify();
    }
}