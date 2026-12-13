package cl.duoc.campuslab.security;

import cl.duoc.campuslab.config.SecurityConfig;
import cl.duoc.campuslab.controller.CatalogProxyController;
import cl.duoc.campuslab.controller.KafkaAdminController;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        CatalogProxyController.class,
        KafkaAdminController.class
})
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://example.test/issuer",
        "campuslab.security.audience=campuslab-test",
        "services.kafka-admin.url=http://localhost:8086",
        "CATALOG_SERVICE_URL=http://localhost:8087"
})
class CatalogKafkaSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private CatalogProxyController catalogController;

    @MockBean
    private KafkaAdminController kafkaController;

    private SimpleGrantedAuthority rol(String nombre) {
        return new SimpleGrantedAuthority("ROLE_" + nombre);
    }

    @Test
    void catalogSinJwtRetorna401() throws Exception {
        mvc.perform(get("/api/catalog/resources"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void catalogEstudiantePuedeConsultar() throws Exception {
        when(catalogController.list())
                .thenReturn(ResponseEntity.ok("[]"));

        mvc.perform(get("/api/catalog/resources")
                .with(jwt().authorities(rol("ESTUDIANTE"))))
                .andExpect(status().isOk());
    }

    @Test
    void catalogEstudianteNoPuedeCrearRecursos() throws Exception {
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/catalog/resources")
                        .with(jwt().authorities(rol("ESTUDIANTE")))
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{}")
        ).andExpect(status().isForbidden());
    }

    @Test
    void catalogTecnicoPuedeConsultar() throws Exception {
        when(catalogController.list())
                .thenReturn(ResponseEntity.ok("[]"));

        mvc.perform(get("/api/catalog/resources")
                .with(jwt().authorities(rol("TECNICO"))))
                .andExpect(status().isOk());
    }

    @Test
    void catalogAdminPuedeConsultar() throws Exception {
        when(catalogController.list())
                .thenReturn(ResponseEntity.ok("[]"));

        mvc.perform(get("/api/catalog/resources")
                .with(jwt().authorities(rol("ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void kafkaLagSinJwtRetorna401() throws Exception {
        mvc.perform(get("/api/kafka/groups/grupo-qa/lag"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void kafkaLagTecnicoRetorna403() throws Exception {
        mvc.perform(get("/api/kafka/groups/grupo-qa/lag")
                .with(jwt().authorities(rol("TECNICO"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void kafkaLagAdminPuedeConsultar() throws Exception {
        org.mockito.Mockito.doReturn(
                ResponseEntity.ok("{\"lag\":0}")
        ).when(kafkaController).getConsumerLag(eq("grupo-qa"));

        mvc.perform(get("/api/kafka/groups/grupo-qa/lag")
                .with(jwt().authorities(rol("ADMIN"))))
                .andExpect(status().isOk());
    }
}