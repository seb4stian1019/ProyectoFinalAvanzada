package com.universidad.solicitudes.application.dto;

import java.util.UUID;

public record ReglaClasificacionDTO(
        UUID id,
        String nombre,
        boolean activa,
        String condicion,
        String categoriaResultante
) {}
