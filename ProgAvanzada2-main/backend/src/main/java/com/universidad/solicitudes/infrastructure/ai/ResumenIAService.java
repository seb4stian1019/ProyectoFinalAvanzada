package com.universidad.solicitudes.infrastructure.ai;

import com.universidad.solicitudes.application.dto.RegistroSeguimientoDTO;
import com.universidad.solicitudes.application.dto.SolicitudAcademicaDTO;
import com.universidad.solicitudes.application.service.SolicitudService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Servicio de IA para análisis y resumen de solicitudes académicas (RF-09, RF-11).
 *
 * Estrategia:
 *   1. Si ANTHROPIC_API_KEY está definida → llama a Claude (claude-3-haiku-20240307).
 *   2. Si no → ejecuta el motor de análisis local (fallback inteligente).
 *
 * Arquitectura desacoplada: el sistema funciona completamente sin la IA (RF-11).
 */
@Service
public class ResumenIAService {

    private static final Logger log = LoggerFactory.getLogger(ResumenIAService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String ANTHROPIC_URL = "https://api.anthropic.com";
    private static final String MODEL = "claude-3-haiku-20240307";

    private final SolicitudService solicitudService;
    private final WebClient webClient;

    @Value("${anthropic.api-key:#{null}}")
    private String apiKey;

    public ResumenIAService(SolicitudService solicitudService, WebClient.Builder webClientBuilder) {
        this.solicitudService = solicitudService;
        this.webClient = webClientBuilder.baseUrl(ANTHROPIC_URL).build();
    }

    // ─── Estado del modo IA ──────────────────────────────────────

    public boolean isModoClaudeActivo() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String getModoIA() {
        return isModoClaudeActivo() ? "claude" : "local";
    }

    // ─── Punto de entrada principal ──────────────────────────────

    public String generarResumenHistorial(UUID solicitudId) {
        SolicitudAcademicaDTO solicitud = solicitudService.obtenerPorId(solicitudId);
        List<RegistroSeguimientoDTO> seguimientos = solicitudService.obtenerSeguimientos(solicitudId);

        if (seguimientos.isEmpty()) {
            return "⚠️ Esta solicitud aún no tiene movimientos registrados en el sistema.";
        }

        if (apiKey != null && !apiKey.isBlank()) {
            try {
                log.info("Llamando a Anthropic Claude para solicitud {}", solicitudId);
                return llamarClaudeAPI(solicitud, seguimientos);
            } catch (Exception e) {
                log.warn("Fallo al llamar a Claude API ({}). Usando análisis local.", e.getMessage());
            }
        } else {
            log.info("ANTHROPIC_API_KEY no configurada. Usando análisis local para solicitud {}", solicitudId);
        }

        return analisisLocal(solicitud, seguimientos);
    }

    // ─── Integración real con Anthropic Claude ────────────────────

    private String llamarClaudeAPI(SolicitudAcademicaDTO solicitud,
                                    List<RegistroSeguimientoDTO> seguimientos) {
        String prompt = construirPrompt(solicitud, seguimientos);

        Map<String, Object> requestBody = Map.of(
            "model", MODEL,
            "max_tokens", 600,
            "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        Map<?, ?> response = webClient.post()
            .uri("/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("content-type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(Map.class)
            .block();

        if (response == null) throw new RuntimeException("Respuesta nula de Anthropic");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");
        if (content == null || content.isEmpty()) throw new RuntimeException("Contenido vacío");

        String textoIA = (String) content.get(0).get("text");
        return "🤖 [Análisis Claude AI]\n" + textoIA;
    }

    private String construirPrompt(SolicitudAcademicaDTO s,
                                    List<RegistroSeguimientoDTO> seguimientos) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres un asistente académico universitario. Analiza esta solicitud académica y genera ");
        sb.append("un resumen ejecutivo claro y profesional en español.\n\n");
        sb.append("DATOS DE LA SOLICITUD:\n");
        sb.append("- Estado actual: ").append(s.estado()).append("\n");
        sb.append("- Tipo: ").append(s.tipoSolicitud()).append("\n");
        sb.append("- Categoría: ").append(s.categoria()).append("\n");
        sb.append("- Prioridad: ").append(s.nivelPrioridad()).append("\n");
        sb.append("- Solicitante: ").append(s.solicitanteNombre()).append("\n");
        sb.append("- Gestor asignado: ").append(s.gestorActivoNombre()).append("\n");
        if (s.descripcionSolucion() != null)
            sb.append("- Solución registrada: ").append(s.descripcionSolucion()).append("\n");
        if (s.observacionCierre() != null)
            sb.append("- Observación de cierre: ").append(s.observacionCierre()).append("\n");

        sb.append("\nHISTORIAL DE MOVIMIENTOS (del más antiguo al más reciente):\n");
        for (int i = seguimientos.size() - 1; i >= 0; i--) {
            RegistroSeguimientoDTO seg = seguimientos.get(i);
            sb.append("- [").append(seg.accion()).append("] ").append(seg.comentario()).append("\n");
        }

        sb.append("\nGenera un resumen ejecutivo que incluya:\n");
        sb.append("1. Estado actual del trámite en lenguaje natural\n");
        sb.append("2. Qué acciones se tomaron y por quién\n");
        sb.append("3. Si hay algo pendiente o si el trámite está completo\n");
        sb.append("4. Una recomendación si aplica\n");
        sb.append("Sé conciso, usa máximo 5 párrafos cortos.");

        return sb.toString();
    }

    // ─── Motor de análisis local (fallback) ──────────────────────

    String analisisLocal(SolicitudAcademicaDTO solicitud,
                          List<RegistroSeguimientoDTO> seguimientos) {
        StringBuilder out = new StringBuilder();

        String estado    = solicitud.estado() != null ? solicitud.estado().name() : "DESCONOCIDO";
        String tipo      = formatear(solicitud.tipoSolicitud() != null ? solicitud.tipoSolicitud().name() : null);
        String categoria = solicitud.categoria() != null ? solicitud.categoria().name() : "Sin categoría";
        String prioridad = solicitud.nivelPrioridad() != null ? solicitud.nivelPrioridad().name() : "Sin prioridad";
        String gestor    = solicitud.gestorActivoNombre();

        out.append(iconEstado(estado)).append(" ESTADO ACTUAL: ").append(estado).append("\n");
        out.append("─".repeat(45)).append("\n\n");

        out.append("📋 DIAGNÓSTICO\n");
        out.append(narrativaEstado(estado, tipo, gestor, solicitud)).append("\n\n");

        out.append("🕐 CRONOLOGÍA\n");
        for (int i = seguimientos.size() - 1; i >= 0; i--) {
            RegistroSeguimientoDTO seg = seguimientos.get(i);
            out.append("  ").append(iconAccion(seg.accion())).append(" ")
               .append(seg.fecha() != null ? seg.fecha().format(FMT) : "?")
               .append(" · ").append(formatearAccion(seg.accion())).append("\n");
        }
        out.append("\n");

        out.append("⏱ MÉTRICAS\n");
        var primera = seguimientos.get(seguimientos.size() - 1).fecha();
        var ultima  = seguimientos.get(0).fecha();
        if (primera != null && ultima != null) {
            long horas = ChronoUnit.HOURS.between(primera, ultima);
            long dias  = ChronoUnit.DAYS.between(primera, ultima);
            out.append(dias > 0
                ? "  • Duración: " + dias + " día(s) y " + (horas % 24) + " hora(s)\n"
                : "  • Duración: " + horas + " hora(s)\n");
        }
        out.append("  • Movimientos registrados: ").append(seguimientos.size()).append("\n");
        if (gestor != null) out.append("  • Gestor responsable: ").append(gestor).append("\n");
        out.append("  • Categoría: ").append(categoria)
           .append(" · Prioridad: ").append(prioridad).append("\n\n");

        String patrones = detectarPatrones(seguimientos, estado, prioridad);
        if (!patrones.isEmpty()) {
            out.append("🔍 OBSERVACIONES\n").append(patrones).append("\n");
        }

        out.append("─".repeat(45)).append("\n");
        out.append("⚡ Análisis local · RF-09 cumplido · sin dependencia de servicios externos");
        return out.toString();
    }

    // ─── Narrativa por estado ─────────────────────────────────────

    private String narrativaEstado(String estado, String tipo, String gestor, SolicitudAcademicaDTO s) {
        String cat  = s.categoria()     != null ? s.categoria().name()     : "sin categoría";
        String prio = s.nivelPrioridad() != null ? s.nivelPrioridad().name() : "sin prioridad";
        return switch (estado) {
            case "REGISTRADA"  -> "Solicitud de \"" + tipo + "\" ingresada al sistema, pendiente de clasificación.";
            case "CLASIFICADA" -> "Clasificada como " + cat + " con prioridad " + prio +
                                  ". Esperando asignación a gestor.";
            case "EN_ATENCION" -> "En atención activa por " + safe(gestor, "gestor asignado") +
                                  " con prioridad " + prio + ".";
            case "ATENDIDA"    -> "Solución registrada por " + safe(gestor, "el gestor") +
                                  ". Pendiente de cierre formal.\n  Solución: " +
                                  safe(s.descripcionSolucion(), "—");
            case "CERRADA"     -> "✅ Trámite completado y cerrado. No admite más modificaciones.\n  Cierre: " +
                                  safe(s.observacionCierre(), "Sin observación registrada");
            case "RECHAZADA"   -> "❌ Solicitud rechazada. No será atendida en este ciclo.";
            case "CANCELADA"   -> "⭕ Solicitud cancelada antes de completar su ciclo.";
            default            -> "Estado desconocido: " + estado;
        };
    }

    // ─── Detección de patrones ────────────────────────────────────

    private String detectarPatrones(List<RegistroSeguimientoDTO> segs, String estado, String prioridad) {
        StringBuilder obs = new StringBuilder();

        long reclasificaciones = segs.stream().filter(s -> "RECLASIFICAR".equals(s.accion())).count();
        if (reclasificaciones > 0)
            obs.append("  ⚠️  Reclasificada ").append(reclasificaciones).append(" vez(ces).\n");

        long recalculos = segs.stream().filter(s -> "RECALCULAR_PRIORIDAD".equals(s.accion())).count();
        if (recalculos > 0)
            obs.append("  🔄 Prioridad recalculada por motor de reglas ").append(recalculos).append(" vez(ces).\n");

        if ("URGENTE".equals(prioridad) && !"CERRADA".equals(estado) && !"CANCELADA".equals(estado))
            obs.append("  🚨 Prioridad URGENTE — requiere atención inmediata.\n");

        if (segs.size() >= 6)
            obs.append("  📊 Trámite complejo: ").append(segs.size()).append(" movimientos registrados.\n");

        boolean cicloCompleto = segs.stream().anyMatch(s -> "CERRAR".equals(s.accion()));
        if (cicloCompleto)
            obs.append("  ✅ Ciclo de vida completado satisfactoriamente.\n");

        return obs.toString();
    }

    // ─── Helpers ─────────────────────────────────────────────────

    private String iconEstado(String e) {
        return switch (e) {
            case "REGISTRADA"  -> "🟡";
            case "CLASIFICADA" -> "🔵";
            case "EN_ATENCION" -> "🟠";
            case "ATENDIDA"    -> "🟢";
            case "CERRADA"     -> "⚫";
            case "RECHAZADA"   -> "🔴";
            case "CANCELADA"   -> "⭕";
            default            -> "⚪";
        };
    }

    private String iconAccion(String a) {
        if (a == null) return "•";
        return switch (a) {
            case "CREAR"                -> "📝";
            case "CLASIFICAR"           -> "🏷️";
            case "RECLASIFICAR"         -> "🔄";
            case "ASIGNAR_GESTOR"       -> "👤";
            case "REGISTRAR_SOLUCION"   -> "✅";
            case "CERRAR"               -> "🔒";
            case "RECHAZAR"             -> "❌";
            case "CANCELAR"             -> "⭕";
            case "RECALCULAR_PRIORIDAD" -> "⚡";
            default                     -> "•";
        };
    }

    private String formatearAccion(String a) {
        if (a == null) return "Acción desconocida";
        return switch (a) {
            case "CREAR"                -> "Solicitud registrada";
            case "CLASIFICAR"           -> "Clasificada y priorizada";
            case "RECLASIFICAR"         -> "Reclasificada";
            case "ASIGNAR_GESTOR"       -> "Gestor asignado";
            case "REGISTRAR_SOLUCION"   -> "Solución registrada";
            case "CERRAR"               -> "Cierre formal";
            case "RECHAZAR"             -> "Solicitud rechazada";
            case "CANCELAR"             -> "Solicitud cancelada";
            case "RECALCULAR_PRIORIDAD" -> "Prioridad recalculada";
            default -> a.replace("_", " ").toLowerCase();
        };
    }

    private String formatear(String v) {
        if (v == null || v.isBlank()) return "Sin tipo";
        String s = v.replace("_", " ").toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String safe(String v, String def) {
        return (v != null && !v.isBlank()) ? v : def;
    }
}
