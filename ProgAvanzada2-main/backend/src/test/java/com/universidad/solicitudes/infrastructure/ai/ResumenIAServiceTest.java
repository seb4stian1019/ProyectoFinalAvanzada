package com.universidad.solicitudes.infrastructure.ai;

import com.universidad.solicitudes.application.dto.RegistroSeguimientoDTO;
import com.universidad.solicitudes.application.dto.SolicitudAcademicaDTO;
import com.universidad.solicitudes.application.service.SolicitudService;
import com.universidad.solicitudes.domain.model.enums.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests del servicio de IA (RF-09, RF-11).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ResumenIAService — Análisis inteligente del historial")
class ResumenIAServiceTest {

    @Mock SolicitudService solicitudService;
    @Mock WebClient.Builder webClientBuilder;

    ResumenIAService service;

    UUID solicitudId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        WebClient mockClient = mock(WebClient.class);
        when(webClientBuilder.baseUrl(anyString())).thenReturn(webClientBuilder);
        when(webClientBuilder.build()).thenReturn(mockClient);
        service = new ResumenIAService(solicitudService, webClientBuilder);
    }

    // ── Sin seguimientos ──────────────────────────────────────────

    @Test
    @DisplayName("Sin seguimientos retorna mensaje informativo")
    void sinSeguimientosRetornaMensaje() {
        when(solicitudService.obtenerPorId(solicitudId)).thenReturn(buildDTO("REGISTRADA"));
        when(solicitudService.obtenerSeguimientos(solicitudId)).thenReturn(List.of());

        String resultado = service.generarResumenHistorial(solicitudId);

        assertThat(resultado).contains("no tiene movimientos");
    }

    // ── Análisis local por estado ─────────────────────────────────

    @Test
    @DisplayName("Estado CERRADA se refleja correctamente en el análisis")
    void estadoCerradaReflejadoEnAnalisis() {
        String resultado = service.analisisLocal(buildDTO("CERRADA"), seguimientosCicloCompleto());

        assertThat(resultado).contains("CERRADA");
        assertThat(resultado).doesNotContain("siendo atendida");
        assertThat(resultado).doesNotContain("pendiente");
    }

    @Test
    @DisplayName("Estado EN_ATENCION se refleja correctamente")
    void estadoEnAtencionReflejadoEnAnalisis() {
        String resultado = service.analisisLocal(buildDTO("EN_ATENCION"), List.of(
                seg("CREAR", "Solicitud creada"),
                seg("CLASIFICAR", "Clasificada"),
                seg("ASIGNAR_GESTOR", "Gestor asignado")
        ));

        assertThat(resultado).contains("EN_ATENCION");
        assertThat(resultado).contains("atención");
    }

    @Test
    @DisplayName("Estado REGISTRADA indica pendiente de clasificación")
    void estadoRegistradaIndicaPendiente() {
        String resultado = service.analisisLocal(buildDTO("REGISTRADA"), List.of(
                seg("CREAR", "Solicitud creada")
        ));

        assertThat(resultado).contains("REGISTRADA");
        assertThat(resultado).contains("clasificación");
    }

    @Test
    @DisplayName("Estado RECHAZADA se indica claramente")
    void estadoRechazadaIndicadoClaramente() {
        String resultado = service.analisisLocal(buildDTO("RECHAZADA"), List.of(
                seg("CREAR", "Solicitud creada"),
                seg("CLASIFICAR", "Clasificada"),
                seg("RECHAZAR", "No procede")
        ));

        assertThat(resultado).contains("rechazada");
    }

    @Test
    @DisplayName("Estado CANCELADA se indica claramente")
    void estadoCanceladaIndicadoClaramente() {
        String resultado = service.analisisLocal(buildDTO("CANCELADA"), List.of(
                seg("CREAR", "Solicitud creada"),
                seg("CANCELAR", "Cancelada por solicitante")
        ));

        assertThat(resultado).contains("cancelada");
    }

    // ── Detección de patrones ─────────────────────────────────────

    @Test
    @DisplayName("Detecta reclasificación en el historial")
    void detectaReclasificacion() {
        String resultado = service.analisisLocal(buildDTO("CLASIFICADA"), List.of(
                seg("CREAR", "Creada"),
                seg("CLASIFICAR", "Clasificada"),
                seg("ASIGNAR_GESTOR", "Asignada"),
                seg("RECLASIFICAR", "Reclasificada por error"),
                seg("ASIGNAR_GESTOR", "Reasignada")
        ));

        assertThat(resultado).contains("eclasificada");
    }

    @Test
    @DisplayName("Detecta prioridad URGENTE en estado activo")
    void detectaPrioridadUrgente() {
        SolicitudAcademicaDTO dto = new SolicitudAcademicaDTO(
                solicitudId, "Urgente", EstadoSolicitud.EN_ATENCION,
                TipoSolicitud.HOMOLOGACION, NivelPrioridad.URGENTE,
                "Motor de reglas", CategoriaSolicitud.ACADEMICO,
                MedioIngreso.WEB, LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, "Estudiante", null, null, null);

        String resultado = service.analisisLocal(dto, List.of(
                seg("CREAR", "Creada"),
                seg("CLASIFICAR", "Clasificada URGENTE")
        ));

        assertThat(resultado).contains("URGENTE");
    }

    @Test
    @DisplayName("Detecta ciclo de vida completo")
    void detectaCicloCompleto() {
        String resultado = service.analisisLocal(buildDTO("CERRADA"), seguimientosCicloCompleto());

        assertThat(resultado).contains("completado");
    }

    @Test
    @DisplayName("Detecta recálculo de prioridad")
    void detectaRecalculoPrioridad() {
        String resultado = service.analisisLocal(buildDTO("EN_ATENCION"), List.of(
                seg("CREAR", "Creada"),
                seg("CLASIFICAR", "Clasificada"),
                seg("ASIGNAR_GESTOR", "Asignada"),
                seg("RECALCULAR_PRIORIDAD", "Motor de reglas aplicado")
        ));

        assertThat(resultado).contains("recalculada");
    }

    // ── Métricas ──────────────────────────────────────────────────

    @Test
    @DisplayName("Muestra cantidad de movimientos correctamente")
    void muestraCantidadMovimientos() {
        List<RegistroSeguimientoDTO> segs = seguimientosCicloCompleto();
        String resultado = service.analisisLocal(buildDTO("CERRADA"), segs);

        assertThat(resultado).contains(String.valueOf(segs.size()));
    }

    @Test
    @DisplayName("Análisis incluye cronología en orden correcto (CREAR antes que CERRAR)")
    void incluyeCronologiaOrdenada() {
        String resultado = service.analisisLocal(buildDTO("CERRADA"), seguimientosCicloCompleto());

        // "Solicitud registrada" es el formateo de CREAR, "Cierre formal" es el de CERRAR
        int posCrear  = resultado.indexOf("Solicitud registrada");
        int posCerrar = resultado.indexOf("Cierre formal");
        assertThat(posCrear).isGreaterThanOrEqualTo(0);
        assertThat(posCerrar).isGreaterThanOrEqualTo(0);
        assertThat(posCrear).isLessThan(posCerrar);
    }

    // ── Formato ───────────────────────────────────────────────────

    @Test
    @DisplayName("Análisis incluye iconos de estado")
    void incluyeIconosDeEstado() {
        String resultado = service.analisisLocal(buildDTO("CERRADA"), seguimientosCicloCompleto());
        assertThat(resultado).contains("⚫"); // icono de CERRADA
    }

    @Test
    @DisplayName("Análisis incluye sección CRONOLOGÍA")
    void incluyeSeccionCronologia() {
        String resultado = service.analisisLocal(buildDTO("REGISTRADA"), List.of(
                seg("CREAR", "Creada")));
        assertThat(resultado).contains("CRONOLOGÍA");
    }

    @Test
    @DisplayName("Análisis incluye sección MÉTRICAS")
    void incluyeSeccionMetricas() {
        String resultado = service.analisisLocal(buildDTO("REGISTRADA"), List.of(
                seg("CREAR", "Creada")));
        assertThat(resultado).contains("MÉTRICAS");
    }

    // ── Helpers ───────────────────────────────────────────────────

    private SolicitudAcademicaDTO buildDTO(String estado) {
        return new SolicitudAcademicaDTO(
                solicitudId, "Solicitud de prueba",
                EstadoSolicitud.valueOf(estado),
                TipoSolicitud.HOMOLOGACION, NivelPrioridad.MEDIA,
                "Justificación", CategoriaSolicitud.ACADEMICO,
                MedioIngreso.WEB, LocalDateTime.now(), LocalDateTime.now(),
                "Solución registrada", "Observación cierre",
                null, "María Pérez", null, null, "Carlos Ruiz"); // gestorActivoNombre
    }

    private RegistroSeguimientoDTO seg(String accion, String comentario) {
        return new RegistroSeguimientoDTO(
                UUID.randomUUID(), solicitudId,
                LocalDateTime.now(), comentario, accion,
                UUID.randomUUID(), "Usuario Test");
    }

    private List<RegistroSeguimientoDTO> seguimientosCicloCompleto() {
        LocalDateTime base = LocalDateTime.now().minusHours(3);
        return List.of(
                new RegistroSeguimientoDTO(UUID.randomUUID(), solicitudId, base.plusMinutes(150),
                        "Solicitud cerrada", "CERRAR", UUID.randomUUID(), "Carlos Ruiz"),
                new RegistroSeguimientoDTO(UUID.randomUUID(), solicitudId, base.plusMinutes(120),
                        "Solución registrada", "REGISTRAR_SOLUCION", UUID.randomUUID(), "Carlos Ruiz"),
                new RegistroSeguimientoDTO(UUID.randomUUID(), solicitudId, base.plusMinutes(60),
                        "Gestor asignado", "ASIGNAR_GESTOR", UUID.randomUUID(), "Carlos Ruiz"),
                new RegistroSeguimientoDTO(UUID.randomUUID(), solicitudId, base.plusMinutes(30),
                        "Clasificada", "CLASIFICAR", UUID.randomUUID(), "Carlos Ruiz"),
                new RegistroSeguimientoDTO(UUID.randomUUID(), solicitudId, base,
                        "Solicitud registrada", "CREAR", UUID.randomUUID(), "María Pérez")
        );
    }
}
