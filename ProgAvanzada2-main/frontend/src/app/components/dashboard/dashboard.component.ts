import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { SolicitudService } from '../../services/solicitud.service';
import { SolicitudAcademica, formatEnum } from '../../models/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  solicitudes: SolicitudAcademica[] = [];
  loading = true;

  get registradas() { return this.solicitudes.filter(s => s.estado === 'REGISTRADA').length; }
  get clasificadas() { return this.solicitudes.filter(s => s.estado === 'CLASIFICADA').length; }
  get enAtencion()  { return this.solicitudes.filter(s => s.estado === 'EN_ATENCION').length; }
  get atendidas()   { return this.solicitudes.filter(s => s.estado === 'ATENDIDA').length; }
  get cerradas()    { return this.solicitudes.filter(s => s.estado === 'CERRADA').length; }
  get urgentes()    { return this.solicitudes.filter(s => s.nivelPrioridad === 'URGENTE').length; }
  get recientes()   { return this.solicitudes.slice(0, 5); }

  constructor(public auth: AuthService, private solicitudSvc: SolicitudService) {}

  ngOnInit(): void {
    this.solicitudSvc.listar().subscribe({
      next: data => { this.solicitudes = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  truncar(texto?: string): string {
    if (!texto) return '';
    return texto.length > 50 ? texto.slice(0, 50) + '...' : texto;
  }

  formatTipo(tipo?: string): string { return formatEnum(tipo); }

  estadoClass(estado?: string): string {
    return (estado ?? '').toLowerCase();
  }

  prioridadClass(prioridad?: string): string {
    return (prioridad ?? '').toLowerCase();
  }
}
