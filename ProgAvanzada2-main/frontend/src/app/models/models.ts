export interface LoginRequest {
  email: string;
  contrasena: string;
}

export interface LoginResponse {
  token: string;
  tipo: string;
  usuarioId: string;
  email: string;
  nombreCompleto: string;
  rol: string;
}

export interface SolicitudAcademica {
  id: string;
  descripcion?: string;
  estado?: string;
  tipoSolicitud?: string;
  nivelPrioridad?: string;
  justificacionPrioridad?: string;
  categoria?: string;
  medioIngreso?: string;
  fechaCreacion?: string;
  fechaActualizacion?: string;
  descripcionSolucion?: string;
  observacionCierre?: string;
  solicitanteId?: string;
  solicitanteNombre?: string;
  asignacionActivaId?: string;
  gestorId?: string;
  gestorNombre?: string;
}

export interface SolicitudCrear {
  descripcion: string;
  medioIngreso: string;
  solicitanteId: string;
}

export interface ClasificacionInput {
  tipoSolicitud: string;
  categoria: string;
  nivelPrioridad: string;
  justificacionPrioridad: string;
}

export interface AsignarGestor {
  gestorId: string;
}

export interface Comentario {
  comentario: string;
}

export interface Solucion {
  descripcionSolucion: string;
}

export interface Cierre {
  justificacion: string;
}

export interface RegistroSeguimiento {
  id: string;
  solicitudId?: string;
  fecha?: string;
  comentario?: string;
  accion?: string;
  usuarioId?: string;
  usuarioNombre?: string;
}

export interface CuentaUsuario {
  id: string;
  email: string;
  nombreCompleto: string;
  activo: boolean;
  fechaCreacion?: string;
  perfilId?: string;
  tipoPerfil?: string;
  perfilNombre?: string;
}

// Deben coincidir exactamente con el enum TipoSolicitud del backend
export const TIPOS_SOLICITUD = [
  'REGISTRO_ASIGNATURAS',
  'CANCELACION_ASIGNATURAS',
  'HOMOLOGACION',
  'SOLICITUD_CUPOS',
  'CONSULTA_ACADEMICA',
  'OTRO'
];

export const MEDIOS_INGRESO = ['WEB', 'PRESENCIAL', 'CORREO', 'TELEFONO'];

export const CATEGORIAS = ['ACADEMICO', 'ADMINISTRATIVO', 'FINANCIERO', 'OTRO'];

export const PRIORIDADES = ['BAJA', 'MEDIA', 'ALTA', 'URGENTE'];

export const ESTADOS = ['REGISTRADA', 'CLASIFICADA', 'EN_ATENCION', 'ATENDIDA', 'CERRADA', 'RECHAZADA', 'CANCELADA'];

/** Convierte enum a texto legible: REGISTRO_ASIGNATURAS → Registro Asignaturas */
export function formatEnum(valor?: string): string {
  if (!valor) return '-';
  return valor.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase());
}
