package cl.duoc.campuslab.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/api/notify")
public class NotificationController {

    private final RestClient restClient;

    public NotificationController(
            RestClient.Builder builder,
            @Value("${services.notify.url}") String notifyUrl
    ) {
        this.restClient = builder
                .baseUrl(notifyUrl)
                .build();
    }

    @GetMapping("/history")
    public ResponseEntity<?> getHistory() {
        try {
            String result = restClient
                    .get()
                    .uri("/api/notify/history")
                    .retrieve()
                    .body(String.class);

            return ResponseEntity
                    .ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(result);

        } catch (RestClientResponseException ex) {
            return ResponseEntity
                    .status(ex.getStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"error\":\"No se pudo consultar el historial de notificaciones\"}");
        } catch (org.springframework.web.client.ResourceAccessException ex) {
            return ResponseEntity
                    .status(502)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"error\":\"Servicio de notificaciones no disponible\"}");
        }
    }
}