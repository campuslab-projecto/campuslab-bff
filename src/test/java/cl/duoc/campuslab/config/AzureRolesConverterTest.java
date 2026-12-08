package cl.duoc.campuslab.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AzureRolesConverterTest {

    private final AzureRolesConverter converter =
            new AzureRolesConverter();

    private Jwt createJwt(List<String> roles) {
        return Jwt.withTokenValue("token-de-prueba")
                .header("alg", "none")
                .subject("usuario-prueba")
                .claim("roles", roles)
                .build();
    }

    @Test
    void adminRoleBecomesRoleAdmin() {
        AbstractAuthenticationToken auth =
                converter.convert(createJwt(List.of("ADMIN")));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void administradorRoleBecomesRoleAdmin() {
        AbstractAuthenticationToken auth =
                converter.convert(createJwt(List.of("ADMINISTRADOR")));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void estudianteDoesNotReceiveAdminRole() {
        AbstractAuthenticationToken auth =
                converter.convert(createJwt(List.of("ESTUDIANTE")));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ESTUDIANTE")));

        assertFalse(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void unknownRolesDoNotGrantPermissions() {
        AbstractAuthenticationToken auth =
                converter.convert(createJwt(List.of("DESCONOCIDO")));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().isEmpty());
    }

    @Test
    void roleNamesAreNormalized() {
        AbstractAuthenticationToken auth =
                converter.convert(createJwt(List.of(" tecnico ")));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_TECNICO")));
    }
}