import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { LoginRequest, LoginResponse } from '../models/models';

export interface IAStatus {
  modo: 'claude' | 'local';
  activo: boolean;
  descripcion: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API    = 'http://localhost:8081/api/v1/auth';
  private readonly IA_URL = 'http://localhost:8081/api/v1/ia/status';
  private readonly TOKEN_KEY = 'jwt_token';
  private readonly USER_KEY  = 'current_user';

  private currentUserSubject = new BehaviorSubject<LoginResponse | null>(this.getStoredUser());
  private iaStatusSubject    = new BehaviorSubject<IAStatus | null>(null);

  currentUser$ = this.currentUserSubject.asObservable();
  iaStatus$    = this.iaStatusSubject.asObservable();

  constructor(private http: HttpClient, private router: Router) {
    this.cargarStatusIA();
  }

  login(credentials: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.API}/login`, credentials).pipe(
      tap(response => {
        localStorage.setItem(this.TOKEN_KEY, response.token);
        localStorage.setItem(this.USER_KEY, JSON.stringify(response));
        this.currentUserSubject.next(response);
      })
    );
  }

  logout(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
    this.currentUserSubject.next(null);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return localStorage.getItem(this.TOKEN_KEY);
  }

  isAuthenticated(): boolean {
    return !!this.getToken();
  }

  getCurrentUser(): LoginResponse | null {
    return this.currentUserSubject.value;
  }

  getIAStatus(): IAStatus | null {
    return this.iaStatusSubject.value;
  }

  hasRole(rol: string): boolean {
    return this.getCurrentUser()?.rol === rol;
  }

  isGestorOrAdmin(): boolean {
    const rol = this.getCurrentUser()?.rol;
    return rol === 'GESTOR' || rol === 'ADMINISTRADOR';
  }

  private cargarStatusIA(): void {
    this.http.get<IAStatus>(this.IA_URL).subscribe({
      next:  s => this.iaStatusSubject.next(s),
      error: () => this.iaStatusSubject.next({ modo: 'local', activo: false, descripcion: 'Backend no disponible' })
    });
  }

  private getStoredUser(): LoginResponse | null {
    const stored = localStorage.getItem(this.USER_KEY);
    return stored ? JSON.parse(stored) : null;
  }
}
