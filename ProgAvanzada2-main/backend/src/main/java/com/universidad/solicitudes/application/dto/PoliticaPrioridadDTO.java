package com.universidad.solicitudes.application.dto;

import com.universidad.solicitudes.domain.model.enums.NivelPrioridad;
import java.util.UUID;

public record PoliticaPrioridadDTO(
        UUID id,
        String nombre,
        boolean activa,
        String condicion,
        NivelPrioridad nivelResultante
) {}
