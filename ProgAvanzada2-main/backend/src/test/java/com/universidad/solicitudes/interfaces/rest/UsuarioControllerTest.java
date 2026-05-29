package com.universidad.solicitudes.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.universidad.solicitudes.application.dto.LoginRequestDTO;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de integración de los endpoints de usuarios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("UsuarioController — Gestión de usuarios")
class UsuarioControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String tokenAdmin;
    private String tokenGestor;
    private String tokenSolicitante;

    @BeforeEach
    void setUp() throws Exception {
        tokenAdmin       = login("admin@universidad.edu.co", "admin123");
        tokenGestor      = login("carlos.gestor@universidad.edu.co", "password123");
        tokenSolicitante = login("maria.perez@universidad.edu.co", "password123");
    }

    // ── Listar usuarios ───────────────────────────────────────────

    @Test
    @DisplayName("GET /usuarios — cualquier autenticado puede listar")
    void listarUsuariosAutenticado() throws Exception {
        mockMvc.perform(get("/usuarios")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    @DisplayName("GET /usuarios — sin token retorna 401")
    void listarSinToken() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /usuarios?tipoPerfil=GESTOR — filtra correctamente")
    void listarFiltradoPorPerfil() throws Exception {
        mockMvc.perform(get("/usuarios?tipoPerfil=GESTOR")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoPerfil")
                        .value(org.hamcrest.Matchers.everyItem(
                                org.hamcrest.Matchers.is("GESTOR"))));
    }

    @Test
    @DisplayName("GET /usuarios/perfiles — lista todos los perfiles disponibles")
    void listarPerfiles() throws Exception {
        mockMvc.perform(get("/usuarios/perfiles")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    // ── Crear usuario ─────────────────────────────────────────────

    @Test
    @DisplayName("POST /usuarios — admin puede crear usuario")
    void crearUsuarioComoAdmin() throws Exception {
        String perfilId = obtenerPerfilId("SOLICITANTE");

        Map<String, Object> body = Map.of(
                "email", "nuevo.estudiante@universidad.edu.co",
                "nombreCompleto", "Nuevo Estudiante",
                "contrasena", "password123",
                "perfilId", perfilId);

        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("nuevo.estudiante@universidad.edu.co"))
                .andExpect(jsonPath("$.nombreCompleto").value("Nuevo Estudiante"))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    @DisplayName("POST /usuarios — gestor no puede crear usuarios (403)")
    void crearUsuarioComoGestorForbidden() throws Exception {
        String perfilId = obtenerPerfilId("SOLICITANTE");

        Map<String, Object> body = Map.of(
                "email", "test@universidad.edu.co",
                "nombreCompleto", "Test",
                "contrasena", "pass123",
                "perfilId", perfilId);

        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /usuarios — solicitante no puede crear usuarios (403)")
    void crearUsuarioComoSolicitanteForbidden() throws Exception {
        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /usuarios — email duplicado retorna error")
    void crearUsuarioEmailDuplicado() throws Exception {
        String perfilId = obtenerPerfilId("SOLICITANTE");

        Map<String, Object> body = Map.of(
                "email", "admin@universidad.edu.co", // ya existe
                "nombreCompleto", "Duplicado",
                "contrasena", "pass123",
                "perfilId", perfilId);

        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /usuarios — sin email retorna 400")
    void crearUsuarioSinEmail() throws Exception {
        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreCompleto\":\"Test\",\"contrasena\":\"pass\"}"))
                .andExpect(status().isBadRequest());
    }

    // ── Obtener usuario por ID ────────────────────────────────────

    @Test
    @DisplayName("GET /usuarios/{id} retorna usuario correcto")
    void obtenerUsuarioPorId() throws Exception {
        String userId = obtenerAdminId();

        mockMvc.perform(get("/usuarios/" + userId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@universidad.edu.co"));
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String login(String email, String pass) throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO(email, pass))))
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String obtenerPerfilId(String tipo) throws Exception {
        MvcResult r = mockMvc.perform(get("/usuarios/perfiles")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andReturn();
        var perfiles = objectMapper.readTree(r.getResponse().getContentAsString());
        for (var p : perfiles) {
            if (tipo.equals(p.get("tipoPerfil").asText())) return p.get("id").asText();
        }
        throw new RuntimeException("Perfil no encontrado: " + tipo);
    }

    private String obtenerAdminId() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequestDTO("admin@universidad.edu.co", "admin123"))))
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("usuarioId").asText();
    }
}
