import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { SolicitudService } from '../../../services/solicitud.service';
import { AuthService } from '../../../services/auth.service';
import { SolicitudAcademica, ESTADOS, PRIORIDADES, TIPOS_SOLICITUD, formatEnum } from '../../../models/models';

@Component({
  selector: 'app-solicitud-lista',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './solicitud-lista.component.html',
  styleUrl: './solicitud-lista.component.scss'
})
export class SolicitudListaComponent implements OnInit {
  solicitudes: SolicitudAcademica[] = [];
  loading = true;
  error = '';

  filtroEstado = '';
  filtroPrioridad = '';
  filtroTipo = '';

  estados = ESTADOS;
  prioridades = PRIORIDADES;
  tipos = TIPOS_SOLICITUD;

  constructor(private svc: SolicitudService, public auth: AuthService) {}

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.loading = true;
    const filtros: any = {};
    if (this.filtroEstado) filtros.estado = this.filtroEstado;
    if (this.filtroPrioridad) filtros.prioridad = this.filtroPrioridad;
    if (this.filtroTipo) filtros.tipo = this.filtroTipo;

    this.svc.listar(filtros).subscribe({
      next: data => { this.solicitudes = data; this.loading = false; },
      error: () => { this.error = 'Error al cargar solicitudes.'; this.loading = false; }
    });
  }

  limpiarFiltros(): void {
    this.filtroEstado = '';
    this.filtroPrioridad = '';
    this.filtroTipo = '';
    this.cargar();
  }

  truncar(texto?: string): string {
    if (!texto) return '';
    return texto.length > 45 ? texto.slice(0, 45) + '...' : texto;
  }

  formatTipo(tipo?: string): string { return formatEnum(tipo); }

  estadoClass(estado?: string): string {
    return (estado ?? '').toLowerCase();
  }

  prioridadClass(prioridad?: string): string {
    return (prioridad ?? '').toLowerCase();
  }
}
