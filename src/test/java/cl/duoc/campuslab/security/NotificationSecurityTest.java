package cl.duoc.campuslab.security;

import cl.duoc.campuslab.config.SecurityConfig;
import cl.duoc.campuslab.controller.NotificationController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = NotificationController.class
)
@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(SecurityConfig.class)
@org.springframework.test.context.TestPropertySource(
        properties = {
                "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://example.test/issuer",
                "campuslab.security.audience=campuslab-test",
                "services.notify.url=http://localhost:8083"
        }
)
class NotificationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean(answer = org.mockito.Answers.RETURNS_DEEP_STUBS)
    private RestClient.Builder restClientBuilder;

    @Test
    void unauthenticatedUserReceives401() throws Exception {
        mockMvc.perform(get("/api/notify/history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserWithoutAdminRoleReceives403() throws Exception {
        mockMvc.perform(
                get("/api/notify/history")
                        .with(jwt().authorities(
                                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                                        "ROLE_ESTUDIANTE"
                                )
                        ))
        ).andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessHistory() throws Exception {
        mockMvc.perform(
                get("/api/notify/history")
                        .with(jwt().authorities(
                                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                                        "ROLE_ADMIN"
                                )
                        ))
        ).andExpect(status().isOk());
    }
}