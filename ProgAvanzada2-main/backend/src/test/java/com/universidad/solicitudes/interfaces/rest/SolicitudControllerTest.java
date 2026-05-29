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
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de integración de los endpoints de solicitudes.
 * Cubre el ciclo de vida completo con autenticación real JWT.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("SolicitudController — Endpoints REST del ciclo de vida")
class SolicitudControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String tokenAdmin;
    private String tokenGestor;
    private String tokenSolicitante;
    private String solicitanteId;
    private String gestorId;

    @BeforeEach
    void setUp() throws Exception {
        tokenAdmin      = login("admin@universidad.edu.co",           "admin123");
        tokenGestor     = login("carlos.gestor@universidad.edu.co",   "password123");
        tokenSolicitante= login("maria.perez@universidad.edu.co",     "password123");
        solicitanteId   = getUserId("maria.perez@universidad.edu.co", "password123");
        gestorId        = getUserId("carlos.gestor@universidad.edu.co","password123");
    }

    // ── Crear solicitud ───────────────────────────────────────────

    @Test
    @DisplayName("POST /solicitudes — solicitante puede crear solicitud")
    void crearSolicitudComoSolicitante() throws Exception {
        Map<String, Object> body = Map.of(
                "descripcion", "Necesito homologar Algoritmos I",
                "medioIngreso", "WEB",
                "solicitanteId", solicitanteId);

        mockMvc.perform(post("/solicitudes")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("REGISTRADA"))
                .andExpect(jsonPath("$.descripcion").value("Necesito homologar Algoritmos I"));
    }

    @Test
    @DisplayName("POST /solicitudes — sin token retorna 401")
    void crearSolicitudSinToken() throws Exception {
        Map<String, Object> body = Map.of("descripcion", "Test", "medioIngreso", "WEB");

        mockMvc.perform(post("/solicitudes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /solicitudes — sin descripción retorna 400")
    void crearSolicitudSinDescripcion() throws Exception {
        Map<String, Object> body = Map.of("medioIngreso", "WEB");

        mockMvc.perform(post("/solicitudes")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    // ── Listar solicitudes ────────────────────────────────────────

    @Test
    @DisplayName("GET /solicitudes — usuario autenticado puede listar")
    void listarSolicitudesAutenticado() throws Exception {
        mockMvc.perform(get("/solicitudes")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("GET /solicitudes — sin token retorna 401")
    void listarSolicitudesSinToken() throws Exception {
        mockMvc.perform(get("/solicitudes"))
                .andExpect(status().isUnauthorized());
    }

    // ── Ciclo de vida completo ────────────────────────────────────

    @Test
    @DisplayName("Ciclo completo: crear → clasificar → asignar → solución → cerrar")
    void cicloDeVidaCompleto() throws Exception {
        // 1. Crear
        String solicitudId = crearSolicitud("Homologación de Algoritmos urgente");

        // 2. Clasificar (gestor)
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/clasificar")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tipoSolicitud", "HOMOLOGACION",
                                "categoria", "ACADEMICO",
                                "nivelPrioridad", "ALTA",
                                "justificacionPrioridad", "Materia crítica"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CLASIFICADA"));

        // 3. Asignar gestor
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/asignar-gestor")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("gestorId", gestorId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_ATENCION"));

        // 4. Registrar solución
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/registrar-solucion")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "descripcionSolucion", "Homologación aprobada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ATENDIDA"));

        // 5. Cerrar
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/cerrar")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "justificacion", "Proceso completado satisfactoriamente"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"));
    }

    @Test
    @DisplayName("Clasificar — solicitante no puede clasificar (403)")
    void clasificarComoSolicitanteForbidden() throws Exception {
        String solicitudId = crearSolicitud("Test solicitud");

        mockMvc.perform(post("/solicitudes/" + solicitudId + "/clasificar")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tipoSolicitud", "HOMOLOGACION",
                                "categoria", "ACADEMICO",
                                "nivelPrioridad", "MEDIA",
                                "justificacionPrioridad", "Test"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Transición inválida retorna 400 con mensaje descriptivo")
    void transicionInvalidaRetorna400() throws Exception {
        String solicitudId = crearSolicitud("Test estado inválido");

        // Intentar cerrar sin pasar por el ciclo completo
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/cerrar")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("justificacion", "intento"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Rechazar desde CLASIFICADA cambia estado a RECHAZADA")
    void rechazarDesdeClasificada() throws Exception {
        String solicitudId = crearSolicitud("Solicitud a rechazar");
        clasificar(solicitudId);

        mockMvc.perform(post("/solicitudes/" + solicitudId + "/rechazar")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comentario", "No procede"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));
    }

    @Test
    @DisplayName("Cancelar desde REGISTRADA cambia estado a CANCELADA")
    void cancelarDesdeRegistrada() throws Exception {
        String solicitudId = crearSolicitud("Solicitud a cancelar");

        mockMvc.perform(post("/solicitudes/" + solicitudId + "/cancelar")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comentario", "Ya no necesito"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    @Test
    @DisplayName("GET /solicitudes/{id} retorna solicitud por id")
    void obtenerSolicitudPorId() throws Exception {
        String solicitudId = crearSolicitud("Solicitud específica");

        mockMvc.perform(get("/solicitudes/" + solicitudId)
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(solicitudId))
                .andExpect(jsonPath("$.descripcion").value("Solicitud específica"));
    }

    @Test
    @DisplayName("GET /solicitudes/id-inexistente retorna 404")
    void obtenerSolicitudInexistente() throws Exception {
        mockMvc.perform(get("/solicitudes/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Recalcular prioridad retorna solicitud actualizada")
    void recalcularPrioridadEndpoint() throws Exception {
        String solicitudId = crearSolicitud("solicitud urgente");

        mockMvc.perform(post("/solicitudes/" + solicitudId + "/recalcular-prioridad")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivelPrioridad").exists());
    }

    @Test
    @DisplayName("GET /solicitudes/{id}/seguimientos retorna historial")
    void obtenerSeguimientos() throws Exception {
        String solicitudId = crearSolicitud("Solicitud con historial");

        mockMvc.perform(get("/solicitudes/" + solicitudId + "/seguimientos")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].accion").value("CREAR"));
    }

    @Test
    @DisplayName("Filtrar por estado devuelve solo solicitudes en ese estado")
    void filtrarPorEstado() throws Exception {
        crearSolicitud("Solicitud filtro 1");
        crearSolicitud("Solicitud filtro 2");

        mockMvc.perform(get("/solicitudes?estado=REGISTRADA")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].estado").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("REGISTRADA"))));
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String login(String email, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequestDTO(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .get("token").asText();
    }

    private String getUserId(String email, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequestDTO(email, password))))
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .get("usuarioId").asText();
    }

    private String crearSolicitud(String descripcion) throws Exception {
        MvcResult r = mockMvc.perform(post("/solicitudes")
                        .header("Authorization", "Bearer " + tokenSolicitante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "descripcion", descripcion,
                                "medioIngreso", "WEB",
                                "solicitanteId", solicitanteId))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .get("id").asText();
    }

    private void clasificar(String solicitudId) throws Exception {
        mockMvc.perform(post("/solicitudes/" + solicitudId + "/clasificar")
                        .header("Authorization", "Bearer " + tokenGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tipoSolicitud", "HOMOLOGACION",
                                "categoria", "ACADEMICO",
                                "nivelPrioridad", "MEDIA",
                                "justificacionPrioridad", "Test"))))
                .andExpect(status().isOk());
    }
}
