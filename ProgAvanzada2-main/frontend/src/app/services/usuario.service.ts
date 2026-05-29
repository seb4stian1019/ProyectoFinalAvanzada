import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CuentaUsuario } from '../models/models';

export interface PerfilDTO {
  id: string;
  tipoPerfil: string;
  nombre: string;
}

export interface CrearUsuarioDTO {
  email: string;
  nombreCompleto: string;
  contrasena: string;
  perfilId: string;
}

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly API     = 'http://localhost:8081/api/v1/usuarios';
  private readonly PERFILES = 'http://localhost:8081/api/v1/usuarios/perfiles';

  constructor(private http: HttpClient) {}

  listar(filtros?: { activo?: boolean; tipoPerfil?: string }): Observable<CuentaUsuario[]> {
    let url = this.API;
    const params: string[] = [];
    if (filtros?.activo !== undefined) params.push(`activo=${filtros.activo}`);
    if (filtros?.tipoPerfil) params.push(`tipoPerfil=${filtros.tipoPerfil}`);
    if (params.length) url += '?' + params.join('&');
    return this.http.get<CuentaUsuario[]>(url);
  }

  listarGestores(): Observable<CuentaUsuario[]> {
    return this.listar({ activo: true, tipoPerfil: 'GESTOR' });
  }

  listarPerfiles(): Observable<PerfilDTO[]> {
    return this.http.get<PerfilDTO[]>(this.PERFILES);
  }

  crear(dto: CrearUsuarioDTO): Observable<CuentaUsuario> {
    return this.http.post<CuentaUsuario>(this.API, dto);
  }

  activarDesactivar(id: string, activo: boolean): Observable<CuentaUsuario> {
    return this.http.patch<CuentaUsuario>(`${this.API}/${id}`, { activo });
  }
}
