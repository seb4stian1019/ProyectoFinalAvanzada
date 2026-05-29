package com.universidad.solicitudes.application.dto;

import java.util.UUID;

public record LoginResponseDTO(
        String token,
        String tipo,
        UUID usuarioId,
        String email,
        String nombreCompleto,
        String rol
) {}
