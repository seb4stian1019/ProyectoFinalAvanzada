package com.universidad.solicitudes.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.universidad.solicitudes.application.dto.LoginRequestDTO;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de integración del endpoint de autenticación.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("AuthController — Endpoints de autenticación")
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    // ── Login exitoso ─────────────────────────────────────────────

    @Test
    @DisplayName("Login con credenciales válidas retorna JWT y datos del usuario")
    void loginCredencialesValidas() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO(
                "admin@universidad.edu.co", "admin123");

        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.email").value("admin@universidad.edu.co"))
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
        assertThat(token.split("\\.")).hasSize(3); // formato JWT válido
    }

    @Test
    @DisplayName("Login de gestor retorna rol GESTOR")
    void loginGestorRetornaRolCorrecto() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO(
                "carlos.gestor@universidad.edu.co", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("GESTOR"))
                .andExpect(jsonPath("$.nombreCompleto").value("Carlos Ruiz"));
    }

    @Test
    @DisplayName("Login de solicitante retorna rol SOLICITANTE")
    void loginSolicitanteRetornaRolCorrecto() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO(
                "maria.perez@universidad.edu.co", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));
    }

    // ── Login fallido ─────────────────────────────────────────────

    @Test
    @DisplayName("Login con contraseña incorrecta retorna 401")
    void loginContrasenaIncorrecta() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO(
                "admin@universidad.edu.co", "contrasenaMal");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login con email inexistente retorna 401")
    void loginEmailInexistente() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO(
                "noexiste@universidad.edu.co", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login sin email retorna 400")
    void loginSinEmail() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasena\":\"password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Login sin contraseña retorna 400")
    void loginSinContrasena() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@universidad.edu.co\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Login con email mal formado retorna 400")
    void loginEmailMalFormado() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("no-es-un-email", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
