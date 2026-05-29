package com.universidad.solicitudes.domain;

import com.universidad.solicitudes.domain.model.*;
import com.universidad.solicitudes.domain.model.enums.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests unitarios de la máquina de estados de SolicitudAcademica.
 * Valida todas las transiciones válidas e inválidas (RF-04).
 */
@DisplayName("SolicitudAcademica — Máquina de Estados")
class SolicitudAcademicaTest {

    private SolicitudAcademica solicitud;
    private CuentaUsuario gestorActivo;
    private CuentaUsuario gestorInactivo;

    @BeforeEach
    void setUp() {
        Perfil perfilSolicitante = new Perfil(TipoPerfil.SOLICITANTE, "Estudiante");
        Perfil perfilGestor      = new Perfil(TipoPerfil.GESTOR, "Gestor");

        CuentaUsuario solicitante = new CuentaUsuario(
                "estudiante@uni.edu.co", "Ana García", "pass123", perfilSolicitante);

        gestorActivo   = new CuentaUsuario("gestor@uni.edu.co", "Carlos Ruiz", "pass123", perfilGestor);
        gestorInactivo = new CuentaUsuario("inactivo@uni.edu.co", "Pedro Pérez", "pass123", perfilGestor);
        gestorInactivo.setActivo(false);

        solicitud = new SolicitudAcademica("Solicitud de prueba", MedioIngreso.WEB, solicitante);
    }

    // ── Estado inicial ────────────────────────────────────────────

    @Test
    @DisplayName("Nueva solicitud inicia en estado REGISTRADA")
    void nuevaSolicitudIniciaEnRegistrada() {
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.REGISTRADA);
    }

    @Test
    @DisplayName("Nueva solicitud tiene descripción correcta")
    void nuevaSolicitudTieneDescripcion() {
        assertThat(solicitud.getDescripcion()).isEqualTo("Solicitud de prueba");
    }

    @Test
    @DisplayName("Nueva solicitud tiene fecha de creación")
    void nuevaSolicitudTieneFechaCreacion() {
        assertThat(solicitud.getFechaCreacion()).isNotNull();
    }

    // ── REGISTRADA → CLASIFICADA ──────────────────────────────────

    @Test
    @DisplayName("Clasificar desde REGISTRADA cambia estado a CLASIFICADA")
    void clasificarDesdeRegistrada() {
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.ALTA, "Trámite urgente");

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CLASIFICADA);
        assertThat(solicitud.getTipoSolicitud()).isEqualTo(TipoSolicitud.HOMOLOGACION);
        assertThat(solicitud.getCategoria()).isEqualTo(CategoriaSolicitud.ACADEMICO);
        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.ALTA);
        assertThat(solicitud.getJustificacionPrioridad()).isEqualTo("Trámite urgente");
    }

    @Test
    @DisplayName("Clasificar desde estado != REGISTRADA lanza excepción")
    void clasificarDesdeEstadoInvalido() {
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.MEDIA, "Just");

        assertThatThrownBy(() ->
                solicitud.clasificar(TipoSolicitud.OTRO, CategoriaSolicitud.OTRO,
                        NivelPrioridad.BAJA, "Re-clasificar"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CLASIFICADA");
    }

    // ── CLASIFICADA → EN_ATENCION ─────────────────────────────────

    @Test
    @DisplayName("Asignar gestor activo desde CLASIFICADA → EN_ATENCION")
    void asignarGestorActivo() {
        clasificarSolicitud();

        AsignacionGestor asignacion = solicitud.asignarGestor(gestorActivo);

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_ATENCION);
        assertThat(asignacion).isNotNull();
        assertThat(asignacion.getGestor()).isEqualTo(gestorActivo);
        assertThat(asignacion.isActiva()).isTrue();
    }

    @Test
    @DisplayName("Asignar gestor inactivo lanza excepción")
    void asignarGestorInactivo() {
        clasificarSolicitud();

        assertThatThrownBy(() -> solicitud.asignarGestor(gestorInactivo))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no está activo");
    }

    @Test
    @DisplayName("Asignar gestor desde estado != CLASIFICADA lanza excepción")
    void asignarGestorEstadoInvalido() {
        assertThatThrownBy(() -> solicitud.asignarGestor(gestorActivo))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("REGISTRADA");
    }

    // ── CLASIFICADA → RECHAZADA ───────────────────────────────────

    @Test
    @DisplayName("Rechazar desde CLASIFICADA → RECHAZADA (terminal)")
    void rechazarDesdeClasificada() {
        clasificarSolicitud();
        solicitud.rechazar();

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.RECHAZADA);
        assertThat(solicitud.getEstado().esTerminal()).isTrue();
    }

    @Test
    @DisplayName("No se puede rechazar desde REGISTRADA")
    void rechazarDesdeRegistradaFalla() {
        assertThatThrownBy(solicitud::rechazar)
                .isInstanceOf(IllegalStateException.class);
    }

    // ── EN_ATENCION → ATENDIDA ────────────────────────────────────

    @Test
    @DisplayName("Registrar solución desde EN_ATENCION → ATENDIDA")
    void registrarSolucion() {
        clasificarYAsignar();

        solicitud.registrarSolucion("Cupo otorgado en Bases de Datos II");

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.ATENDIDA);
        assertThat(solicitud.getDescripcionSolucion()).isEqualTo("Cupo otorgado en Bases de Datos II");
    }

    @Test
    @DisplayName("No se puede registrar solución desde CLASIFICADA")
    void registrarSolucionEstadoInvalido() {
        clasificarSolicitud();

        assertThatThrownBy(() -> solicitud.registrarSolucion("Solución"))
                .isInstanceOf(IllegalStateException.class);
    }

    // ── ATENDIDA → CERRADA ────────────────────────────────────────

    @Test
    @DisplayName("Cerrar desde ATENDIDA → CERRADA (terminal)")
    void cerrarDesdeAtendida() {
        clasificarYAsignar();
        solicitud.registrarSolucion("Solución aplicada");

        solicitud.cerrar("Conforme con la solución recibida");

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CERRADA);
        assertThat(solicitud.getObservacionCierre()).isEqualTo("Conforme con la solución recibida");
        assertThat(solicitud.getEstado().esTerminal()).isTrue();
    }

    @Test
    @DisplayName("Cerrar desde EN_ATENCION lanza excepción")
    void cerrarDesdeEnAtencionFalla() {
        clasificarYAsignar();

        assertThatThrownBy(() -> solicitud.cerrar("Observación"))
                .isInstanceOf(IllegalStateException.class);
    }

    // ── ATENDIDA → EN_ATENCION (reabrir) ─────────────────────────

    @Test
    @DisplayName("Reabrir desde ATENDIDA → EN_ATENCION")
    void reabrirDesdeAtendida() {
        clasificarYAsignar();
        solicitud.registrarSolucion("Solución provisional");

        solicitud.reabrir();

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_ATENCION);
        assertThat(solicitud.getDescripcionSolucion()).isNull();
    }

    // ── CANCELAR ─────────────────────────────────────────────────

    @Test
    @DisplayName("Cancelar desde REGISTRADA → CANCELADA")
    void cancelarDesdeRegistrada() {
        solicitud.cancelar();

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CANCELADA);
        assertThat(solicitud.getEstado().esTerminal()).isTrue();
    }

    @Test
    @DisplayName("Cancelar desde EN_ATENCION → CANCELADA")
    void cancelarDesdeEnAtencion() {
        clasificarYAsignar();
        solicitud.cancelar();

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CANCELADA);
    }

    @Test
    @DisplayName("Cancelar desde CLASIFICADA lanza excepción")
    void cancelarDesdeClasificadaFalla() {
        clasificarSolicitud();

        assertThatThrownBy(solicitud::cancelar)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CLASIFICADA");
    }

    // ── RECLASIFICAR ──────────────────────────────────────────────

    @Test
    @DisplayName("Reclasificar desde EN_ATENCION → CLASIFICADA y desactiva asignación")
    void reclasificarDesdeEnAtencion() {
        clasificarYAsignar();
        assertThat(solicitud.getAsignacionActiva()).isNotNull();

        solicitud.reclasificar(TipoSolicitud.OTRO, CategoriaSolicitud.ADMINISTRATIVO,
                NivelPrioridad.URGENTE, "Requiere reclasificación");

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CLASIFICADA);
        assertThat(solicitud.getAsignacionActiva()).isNull();
        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.URGENTE);
    }

    // ── RECALCULAR PRIORIDAD ──────────────────────────────────────

    @Test
    @DisplayName("Recalcular prioridad en estado no terminal funciona")
    void recalcularPrioridadEnEstadoValido() {
        clasificarSolicitud();

        solicitud.recalcularPrioridad(NivelPrioridad.URGENTE, "Motor de reglas: contiene 'urgente'");

        assertThat(solicitud.getNivelPrioridad()).isEqualTo(NivelPrioridad.URGENTE);
        assertThat(solicitud.getJustificacionPrioridad()).contains("urgente");
    }

    @Test
    @DisplayName("Recalcular prioridad en estado terminal lanza excepción")
    void recalcularPrioridadEnEstadoTerminal() {
        clasificarYAsignar();
        solicitud.registrarSolucion("Solución");
        solicitud.cerrar("Cierre");

        assertThatThrownBy(() -> solicitud.recalcularPrioridad(NivelPrioridad.BAJA, ""))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("terminal");
    }

    // ── ESTADOS TERMINALES ────────────────────────────────────────

    @ParameterizedTest
    @EnumSource(value = EstadoSolicitud.class, names = {"CERRADA", "RECHAZADA", "CANCELADA"})
    @DisplayName("Estados terminales reportan esTerminal() = true")
    void estadosTerminalesReportanVerdadero(EstadoSolicitud estado) {
        assertThat(estado.esTerminal()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = EstadoSolicitud.class, names = {"REGISTRADA", "CLASIFICADA", "EN_ATENCION", "ATENDIDA"})
    @DisplayName("Estados no terminales reportan esTerminal() = false")
    void estadosNoTerminalesReportanFalso(EstadoSolicitud estado) {
        assertThat(estado.esTerminal()).isFalse();
    }

    // ── SEGUIMIENTOS ──────────────────────────────────────────────

    @Test
    @DisplayName("Agregar seguimiento incrementa la lista")
    void agregarSeguimiento() {
        solicitud.agregarSeguimiento("Comentario de prueba", null, "CREAR");

        assertThat(solicitud.getSeguimientos()).hasSize(1);
        assertThat(solicitud.getSeguimientos().get(0).getAccion()).isEqualTo("CREAR");
    }

    @Test
    @DisplayName("Ciclo de vida completo happy path")
    void cicloDeVidaCompletoHappyPath() {
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.ALTA, "Homologación prioritaria");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CLASIFICADA);

        solicitud.asignarGestor(gestorActivo);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_ATENCION);

        solicitud.registrarSolucion("Homologación aprobada por coordinación");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.ATENDIDA);

        solicitud.cerrar("Estudiante conforme");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CERRADA);
        assertThat(solicitud.getEstado().esTerminal()).isTrue();
    }

    // ── Helpers ───────────────────────────────────────────────────

    private void clasificarSolicitud() {
        solicitud.clasificar(TipoSolicitud.HOMOLOGACION, CategoriaSolicitud.ACADEMICO,
                NivelPrioridad.MEDIA, "Justificación");
    }

    private void clasificarYAsignar() {
        clasificarSolicitud();
        solicitud.asignarGestor(gestorActivo);
    }
}
