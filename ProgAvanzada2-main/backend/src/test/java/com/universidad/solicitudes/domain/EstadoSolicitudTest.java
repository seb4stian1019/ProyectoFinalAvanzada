package com.universidad.solicitudes.domain;

import com.universidad.solicitudes.domain.model.enums.EstadoSolicitud;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("EstadoSolicitud — Enumeración de ciclo de vida")
class EstadoSolicitudTest {

    @ParameterizedTest
    @EnumSource(value = EstadoSolicitud.class, names = {"CERRADA","RECHAZADA","CANCELADA"})
    @DisplayName("Estados terminales retornan esTerminal()=true")
    void terminalesRetornanTrue(EstadoSolicitud estado) {
        assertThat(estado.esTerminal()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = EstadoSolicitud.class, names = {"REGISTRADA","CLASIFICADA","EN_ATENCION","ATENDIDA"})
    @DisplayName("Estados no terminales retornan esTerminal()=false")
    void noTerminalesRetornanFalse(EstadoSolicitud estado) {
        assertThat(estado.esTerminal()).isFalse();
    }

    @Test
    @DisplayName("Existen exactamente 7 estados")
    void existenSieteEstados() {
        assertThat(EstadoSolicitud.values()).hasSize(7);
    }

    @Test
    @DisplayName("Existen exactamente 3 estados terminales")
    void existenTresEstadosTerminales() {
        long terminales = java.util.Arrays.stream(EstadoSolicitud.values())
                .filter(EstadoSolicitud::esTerminal).count();
        assertThat(terminales).isEqualTo(3);
    }
}
