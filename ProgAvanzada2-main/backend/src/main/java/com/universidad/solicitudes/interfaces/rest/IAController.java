package com.universidad.solicitudes.interfaces.rest;

import com.universidad.solicitudes.infrastructure.ai.ResumenIAService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
public class IAController {

    private final ResumenIAService resumenIAService;

    public IAController(ResumenIAService resumenIAService) {
        this.resumenIAService = resumenIAService;
    }

    /** Genera resumen del historial de una solicitud (RF-09). */
    @GetMapping("/solicitudes/{id}/ia/resumen")
    public ResponseEntity<Map<String, String>> generarResumen(@PathVariable UUID id) {
        String resumen = resumenIAService.generarResumenHistorial(id);
        return ResponseEntity.ok(Map.of("resumen", resumen));
    }

    /**
     * Informa el modo de IA activo.
     * Respuesta: { "modo": "claude" | "local", "activo": true | false, "descripcion": "..." }
     */
    @GetMapping("/ia/status")
    public ResponseEntity<Map<String, Object>> statusIA() {
        boolean claudeActivo = resumenIAService.isModoClaudeActivo();
        return ResponseEntity.ok(Map.of(
                "modo",       resumenIAService.getModoIA(),
                "activo",     claudeActivo,
                "descripcion", claudeActivo
                        ? "Integración activa con Anthropic Claude (claude-3-haiku-20240307)"
                        : "Motor de análisis local — sin dependencia de servicios externos (RF-11)"
        ));
    }
}
