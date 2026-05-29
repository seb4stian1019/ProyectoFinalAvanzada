import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  SolicitudAcademica, SolicitudCrear, ClasificacionInput,
  AsignarGestor, Comentario, Solucion, RegistroSeguimiento
} from '../models/models';

@Injectable({ providedIn: 'root' })
export class SolicitudService {
  private readonly API = 'http://localhost:8081/api/v1/solicitudes';

  constructor(private http: HttpClient) {}

  listar(filtros?: { estado?: string; prioridad?: string; tipo?: string; categoria?: string }): Observable<SolicitudAcademica[]> {
    let params = new HttpParams();
    if (filtros?.estado) params = params.set('estado', filtros.estado);
    if (filtros?.prioridad) params = params.set('prioridad', filtros.prioridad);
    if (filtros?.tipo) params = params.set('tipo', filtros.tipo);
    if (filtros?.categoria) params = params.set('categoria', filtros.categoria);
    return this.http.get<SolicitudAcademica[]>(this.API, { params });
  }

  obtener(id: string): Observable<SolicitudAcademica> {
    return this.http.get<SolicitudAcademica>(`${this.API}/${id}`);
  }

  crear(dto: SolicitudCrear): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(this.API, dto);
  }

  clasificar(id: string, dto: ClasificacionInput): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/clasificar`, dto);
  }

  asignarGestor(id: string, dto: AsignarGestor): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/asignar-gestor`, dto);
  }

  registrarSolucion(id: string, dto: Solucion): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/registrar-solucion`, dto);
  }

  cerrar(id: string, justificacion: string): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/cerrar`, { justificacion });
  }

  cancelar(id: string, dto: Comentario): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/cancelar`, dto);
  }

  rechazar(id: string, dto: Comentario): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/rechazar`, dto);
  }

  recalcularPrioridad(id: string): Observable<SolicitudAcademica> {
    return this.http.post<SolicitudAcademica>(`${this.API}/${id}/recalcular-prioridad`, {});
  }

  obtenerSeguimientos(id: string): Observable<RegistroSeguimiento[]> {
    return this.http.get<RegistroSeguimiento[]>(`${this.API}/${id}/seguimientos`);
  }

  generarResumenIA(id: string): Observable<{ resumen: string }> {
    return this.http.get<{ resumen: string }>(`${this.API}/${id}/ia/resumen`);
  }
}
