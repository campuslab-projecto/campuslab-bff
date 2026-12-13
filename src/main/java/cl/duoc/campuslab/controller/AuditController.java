
package cl.duoc.campuslab.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.InputStream;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final RestClient restClient;

    public AuditController(
            RestClient.Builder builder,
            @Value("${services.audit.url}") String auditUrl
    ) {

        this.restClient = builder
                .baseUrl(auditUrl)
                .build();
    }

    // ==========================================
    // 1. OBTENER TODOS LOS EVENTOS
    // ==========================================

    @GetMapping
    public ResponseEntity<String> getAllEvents(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    ) {

        String response = restClient.get()
                .uri("/api/audit")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        authorization
                )
                .retrieve()
                .body(String.class);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // ==========================================
    // 2. OBTENER EVENTOS DE UNA RESERVA
    // ==========================================

    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<String> getEventsByBookingId(

            @PathVariable Long bookingId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    ) {

        String response = restClient.get()
                .uri(
                        "/api/audit/bookings/{bookingId}",
                        bookingId
                )
                .header(
                        HttpHeaders.AUTHORIZATION,
                        authorization
                )
                .retrieve()
                .body(String.class);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // STREAM SSE AUTENTICADO HACIA AUDITORIA

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> streamAuditEvents(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        StreamingResponseBody stream = output -> {

            restClient.get()
                    .uri("/api/audit/stream")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .exchange((request, response) -> {

                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new IllegalStateException(
                                    "Auditoria SSE HTTP " + response.getStatusCode()
                            );
                        }

                        try (InputStream input = response.getBody()) {

                            byte[] buffer = new byte[1024];
                            int length;

                            while ((length = input.read(buffer)) != -1) {
                                output.write(buffer, 0, length);
                                output.flush();
                            }
                        }

                        return null;
                    });
        };

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(stream);
    }
}
