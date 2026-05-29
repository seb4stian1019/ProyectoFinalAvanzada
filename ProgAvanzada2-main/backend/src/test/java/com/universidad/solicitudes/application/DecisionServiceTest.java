package com.universidad.solicitudes.application;

import com.universidad.solicitudes.application.dto.PoliticaPrioridadDTO;
import com.universidad.solicitudes.application.dto.ReglaClasificacionDTO;
import com.universidad.solicitudes.application.dto.SolicitudAcademicaDTO;
import com.universidad.solicitudes.application.mapper.DomainMapper;
import com.universidad.solicitudes.application.service.DecisionService;
import com.universidad.solicitudes.domain.model.*;
import com.universidad.solicitudes.domain.model.enums.*;
import com.universidad.solicitudes.domain.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios del motor de decisiones (RF-03).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DecisionService — Motor de reglas y priorización")
class DecisionServiceTest {

    @Mock ReglaClasificacionRepository reglaRepo;
    @Mock PoliticaPrioritadRepository  politicaRepo;
    @Mock SolicitudAcademicaRepository solicitudRepo;
    @Mock DomainMapper                 mapper;

    @InjectMocks DecisionService decisionService;

    // ── listarTodasLasReglas ──────────────────────────────────────

    @Test
    @DisplayName("listarTodasLasReglas devuelve DTOs mapeados")
    void listarTodasLasReglasDevuelveDTOs() {
        ReglaClasificacion regla = new ReglaClasificacion("Test", "TIPO=HOMOLOGACION", "ACADEMICO");
        when(reglaRepo.findAll()).thenReturn(List.of(regla));
        when(mapper.toDTO(regla)).thenReturn(
                new ReglaClasificacionDTO(UUID.randomUUID(), "Test", true, "TIPO=HOMOLOGACION", "ACADEMICO"));

        List<ReglaClasificacionDTO> resultado = decisionService.listarTodasLasReglas();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).nombre()).isEqualTo("Test");
    }

    @Test
    @DisplayName("listarTodasLasPoliticas devuelve DTOs mapeados")
    void listarTodasLasPoliticasDevuelveDTOs() {
        PoliticaPrioridad politica = new PoliticaPrioridad("Urgencia", "DESCRIPCION_CONTIENE=urgente", NivelPrioridad.URGENTE);
        when(politicaRepo.findAll()).thenReturn(List.of(politica));
        when(mapper.toDTO(politica)).thenReturn(
                new PoliticaPrioridadDTO(UUID.randomUUID(), "Urgencia", true, "DESCRIPCION_CONTIENE=urgente", NivelPrioridad.URGENTE));

        List<PoliticaPrioridadDTO> resultado = decisionService.listarTodasLasPoliticas();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).nivelResultante()).isEqualTo(NivelPrioridad.URGENTE);
    }

    // ── recalcularPrioridad ───────────────────────────────────────

    @Test
    @DisplayName("recalcularPrioridad aplica política DESCRIPCION_CONTIENE")
    void recalcularPrioridadAplicaDescripcionContiene() {
        UUID id = UUID.randomUUID();
        Perfil perfil = new Perfil(TipoPerfil.SOLICITANTE, "Estudiante");
        CuentaUsuario solicitante = new CuentaUsuario("s@uni.edu", "Estudiante", "pass", perfil);

        SolicitudAcademica solicitud = new SolicitudAcademica(
                "Necesito cupo urgente en BD2", MedioIngreso.WEB, solicitante);
        solicitud.clasificar(TipoSolicitud.SOLICITUD_CUPOS, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.BAJA, "Inicial");

        PoliticaPrioridad politica = new PoliticaPrioridad(
                "Urgencia descripción", "DESCRIPCION_CONTIENE=urgente", NivelPrioridad.URGENTE);

        when(solicitudRepo.findById(id)).thenReturn(Optional.of(solicitud));
        when(politicaRepo.findByActivaTrue()).thenReturn(List.of(politica));
        when(solicitudRepo.save(solicitud)).thenReturn(solicitud);
        when(mapper.toDTO(solicitud)).thenReturn(mockDTO(solicitud));

        SolicitudAcademicaDTO dto = decisionService.recalcularPrioridad(id);

        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.URGENTE);
        verify(solicitudRepo).save(solicitud);
    }

    @Test
    @DisplayName("recalcularPrioridad aplica política TIPO")
    void recalcularPrioridadAplicaTipo() {
        UUID id = UUID.randomUUID();
        Perfil perfil = new Perfil(TipoPerfil.SOLICITANTE, "Estudiante");
        CuentaUsuario solicitante = new CuentaUsuario("s@uni.edu", "Estudiante", "pass", perfil);

        SolicitudAcademica solicitud = new SolicitudAcademica(
                "Homologación de materias", MedioIngreso.CORREO, solicitante);
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.BAJA, "Inicial");

        PoliticaPrioridad politica = new PoliticaPrioridad(
                "Homologaciones prioritarias", "TIPO=HOMOLOGACION", NivelPrioridad.ALTA);

        when(solicitudRepo.findById(id)).thenReturn(Optional.of(solicitud));
        when(politicaRepo.findByActivaTrue()).thenReturn(List.of(politica));
        when(solicitudRepo.save(solicitud)).thenReturn(solicitud);
        when(mapper.toDTO(solicitud)).thenReturn(mockDTO(solicitud));

        decisionService.recalcularPrioridad(id);

        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.ALTA);
    }

    @Test
    @DisplayName("recalcularPrioridad toma la prioridad más alta de múltiples políticas")
    void recalcularPrioridadTomaLaMasAlta() {
        UUID id = UUID.randomUUID();
        Perfil perfil = new Perfil(TipoPerfil.SOLICITANTE, "Estudiante");
        CuentaUsuario solicitante = new CuentaUsuario("s@uni.edu", "Estudiante", "pass", perfil);

        SolicitudAcademica solicitud = new SolicitudAcademica(
                "Homologación urgente", MedioIngreso.WEB, solicitante);
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.BAJA, "");

        PoliticaPrioridad p1 = new PoliticaPrioridad("P1", "TIPO=HOMOLOGACION", NivelPrioridad.ALTA);
        PoliticaPrioridad p2 = new PoliticaPrioridad("P2", "DESCRIPCION_CONTIENE=urgente", NivelPrioridad.URGENTE);

        when(solicitudRepo.findById(id)).thenReturn(Optional.of(solicitud));
        when(politicaRepo.findByActivaTrue()).thenReturn(List.of(p1, p2));
        when(solicitudRepo.save(solicitud)).thenReturn(solicitud);
        when(mapper.toDTO(solicitud)).thenReturn(mockDTO(solicitud));

        decisionService.recalcularPrioridad(id);

        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.URGENTE);
    }

    @Test
    @DisplayName("recalcularPrioridad sin políticas mantiene prioridad actual")
    void recalcularSinPoliticasMantieneActual() {
        UUID id = UUID.randomUUID();
        Perfil perfil = new Perfil(TipoPerfil.SOLICITANTE, "Estudiante");
        CuentaUsuario solicitante = new CuentaUsuario("s@uni.edu", "Estudiante", "pass", perfil);

        SolicitudAcademica solicitud = new SolicitudAcademica("Sin palabras clave", MedioIngreso.WEB, solicitante);
        solicitud.clasificar(TipoSolicitud.OTRO, CategoriaSolicitud.OTRO, NivelPrioridad.MEDIA, "");

        when(solicitudRepo.findById(id)).thenReturn(Optional.of(solicitud));
        when(politicaRepo.findByActivaTrue()).thenReturn(List.of());
        when(solicitudRepo.save(solicitud)).thenReturn(solicitud);
        when(mapper.toDTO(solicitud)).thenReturn(mockDTO(solicitud));

        decisionService.recalcularPrioridad(id);

        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.MEDIA);
    }

    @Test
    @DisplayName("recalcularPrioridad lanza excepción si solicitud no existe")
    void recalcularPrioridadSolicitudNoEncontrada() {
        UUID id = UUID.randomUUID();
        when(solicitudRepo.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> decisionService.recalcularPrioridad(id))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
    }

    // ── Helper ────────────────────────────────────────────────────

    private SolicitudAcademicaDTO mockDTO(SolicitudAcademica s) {
        return new SolicitudAcademicaDTO(
                s.getId(), s.getDescripcion(), s.getEstado(),
                s.getTipoSolicitud(), s.getNivelPrioridad(), s.getJustificacionPrioridad(),
                s.getCategoria(), s.getMedioIngreso(), s.getFechaCreacion(),
                s.getFechaActualizacion(), null, null, // descripcionSolucion, observacionCierre
                null, null,   // solicitanteId, solicitanteNombre
                null, null, null); // asignacionActivaId, gestorActivoId, gestorActivoNombre
    }
}
