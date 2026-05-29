package com.universidad.solicitudes.infrastructure.security;

import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests unitarios del utilitario JWT.
 */
@DisplayName("JwtUtil — Generación y validación de tokens")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    // Base64 de una clave de 256 bits válida para HMAC-SHA256
    private static final String SECRET =
        "c2VjcmV0LWtleS1zb2xpY2l0dWRlcy1hY2FkZW1pY2FzLTIwMjQtc2VjdXJlLWtleS1taW5pbXVtLTI1Ng==";
    private static final long EXPIRATION = 86_400_000L; // 24 h

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", EXPIRATION);
    }

    @Test
    @DisplayName("Genera un token no nulo y no vacío")
    void generaTokenNoVacio() {
        String token = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("Token tiene formato JWT (tres partes separadas por punto)")
    void tokenTieneFormatoJWT() {
        String token = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("Extrae email correctamente del token")
    void extraeEmailCorrectamente() {
        String token = jwtUtil.generateToken("maria@uni.edu.co", "SOLICITANTE");
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("maria@uni.edu.co");
    }

    @Test
    @DisplayName("Extrae rol correctamente del token")
    void extraeRolCorrectamente() {
        String token = jwtUtil.generateToken("admin@uni.edu.co", "ADMINISTRADOR");
        assertThat(jwtUtil.extractRol(token)).isEqualTo("ADMINISTRADOR");
    }

    @Test
    @DisplayName("Token válido pasa la validación")
    void tokenValidoPasaValidacion() {
        String token = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        assertThat(jwtUtil.isTokenValid(token)).isTrue();
    }

    @Test
    @DisplayName("Token malformado no pasa la validación")
    void tokenMalformadoFallaValidacion() {
        assertThat(jwtUtil.isTokenValid("esto.no.es.un.jwt")).isFalse();
    }

    @Test
    @DisplayName("Token vacío no pasa la validación")
    void tokenVacioFallaValidacion() {
        assertThat(jwtUtil.isTokenValid("")).isFalse();
    }

    @Test
    @DisplayName("Token con firma alterada falla la validación")
    void tokenFirmaAlteradaFallaValidacion() {
        String token = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        String tokenAlterado = token.substring(0, token.length() - 5) + "XXXXX";
        assertThat(jwtUtil.isTokenValid(tokenAlterado)).isFalse();
    }

    @Test
    @DisplayName("Token expirado falla la validación")
    void tokenExpiradoFallaValidacion() {
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -1000L); // ya expiró
        String token = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        assertThat(jwtUtil.isTokenValid(token)).isFalse();
    }

    @Test
    @DisplayName("Tokens para distintos usuarios son diferentes")
    void tokensSonUnicos() {
        String t1 = jwtUtil.generateToken("user1@uni.edu.co", "GESTOR");
        String t2 = jwtUtil.generateToken("user2@uni.edu.co", "GESTOR");
        assertThat(t1).isNotEqualTo(t2);
    }

    @Test
    @DisplayName("Tokens con distinto rol son diferentes")
    void tokensConDistintoRolSonDiferentes() {
        String t1 = jwtUtil.generateToken("user@uni.edu.co", "GESTOR");
        String t2 = jwtUtil.generateToken("user@uni.edu.co", "ADMINISTRADOR");
        assertThat(t1).isNotEqualTo(t2);
    }
}
