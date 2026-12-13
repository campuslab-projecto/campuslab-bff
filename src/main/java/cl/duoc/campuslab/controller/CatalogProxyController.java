package cl.duoc.campuslab.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/api/catalog/resources")
public class CatalogProxyController {

    private final RestClient client;

    public CatalogProxyController(
            RestClient.Builder builder,
            @Value("${CATALOG_SERVICE_URL:http://localhost:8087}") String catalogUrl
    ) {
        this.client = builder.baseUrl(catalogUrl).build();
    }

    @GetMapping
    public ResponseEntity<String> list() {
        return forwardGet("/api/catalog/resources", null);
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> find(@PathVariable Long id) {
        return forwardGet("/api/catalog/resources/{id}", id);
    }

    @PostMapping
    public ResponseEntity<String> create(@RequestBody String body) {
        try {
            return clean(client.post()
                    .uri("/api/catalog/resources")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toEntity(String.class));
        } catch (RestClientResponseException ex) {
            return downstreamError(ex);
        } catch (RestClientException ex) {
            return gatewayError();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> update(
            @PathVariable Long id,
            @RequestBody String body) {
        try {
            return clean(client.put()
                    .uri("/api/catalog/resources/{id}", id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toEntity(String.class));
        } catch (RestClientResponseException ex) {
            return downstreamError(ex);
        } catch (RestClientException ex) {
            return gatewayError();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            return client.delete()
                    .uri("/api/catalog/resources/{id}", id)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            return downstreamError(ex);
        } catch (RestClientException ex) {
            return gatewayError();
        }
    }

    private ResponseEntity<String> forwardGet(String path, Long id) {
        try {
            if (id == null) {
                return clean(client.get().uri(path)
                        .retrieve().toEntity(String.class));
            }

            return clean(client.get().uri(path, id)
                    .retrieve().toEntity(String.class));

        } catch (RestClientResponseException ex) {
            return downstreamError(ex);
        } catch (RestClientException ex) {
            return gatewayError();
        }
    }

    // Copia solo estado, Content-Type y cuerpo. Descarta las cabeceras de
    // salto (Transfer-Encoding, Connection, Content-Length...) del microservicio
    // para que Tomcat genere las suyas y no salgan duplicadas.
    private static ResponseEntity<String> clean(ResponseEntity<String> upstream) {
        ResponseEntity.BodyBuilder builder =
                ResponseEntity.status(upstream.getStatusCode());
        MediaType contentType = upstream.getHeaders().getContentType();
        if (contentType != null) {
            builder.contentType(contentType);
        }
        return builder.body(upstream.getBody());
    }

    private ResponseEntity<String> downstreamError(
            RestClientResponseException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(ex.getResponseBodyAsString());
    }

    private ResponseEntity<String> gatewayError() {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("{\"error\":\"Catalog no disponible\"}");
    }
}