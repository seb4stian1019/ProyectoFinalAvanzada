import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { SolicitudService } from '../../../services/solicitud.service';
import { UsuarioService } from '../../../services/usuario.service';
import { AuthService } from '../../../services/auth.service';
import { SolicitudAcademica, RegistroSeguimiento, CuentaUsuario, CATEGORIAS, PRIORIDADES, TIPOS_SOLICITUD, formatEnum } from '../../../models/models';

@Component({
  selector: 'app-solicitud-detalle',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './solicitud-detalle.component.html',
  styleUrl: './solicitud-detalle.component.scss'
})
export class SolicitudDetalleComponent implements OnInit {
  solicitud: SolicitudAcademica | null = null;
  seguimientos: RegistroSeguimiento[] = [];
  gestores: CuentaUsuario[] = [];
  loading = true;
  error = '';
  accionMsg = '';
  activeForm = '';
  resumenIA = '';
  loadingIA = false;

  form = {
    tipoSolicitud: '', categoria: '', nivelPrioridad: '', justificacionPrioridad: '',
    gestorId: '', descripcionSolucion: '', justificacion: '', comentario: ''
  };

  categorias = CATEGORIAS;
  prioridades = PRIORIDADES;
  tipos = TIPOS_SOLICITUD;

  constructor(
    private route: ActivatedRoute,
    private svc: SolicitudService,
    private usuarioSvc: UsuarioService,
    public auth: AuthService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id')!;
    this.cargar(id);
    if (this.auth.isGestorOrAdmin()) {
      this.usuarioSvc.listarGestores().subscribe(g => this.gestores = g);
    }
  }

  cargar(id: string): void {
    this.loading = true;
    this.svc.obtener(id).subscribe({
      next: s => {
        this.solicitud = s;
        this.loading = false;
        this.svc.obtenerSeguimientos(id).subscribe(seg => this.seguimientos = seg);
      },
      error: () => { this.error = 'No se pudo cargar la solicitud.'; this.loading = false; }
    });
  }

  get id(): string { return this.solicitud?.id ?? ''; }

  toggleForm(name: string): void {
    this.activeForm = this.activeForm === name ? '' : name;
    this.error = '';
    this.accionMsg = '';
  }

  ejecutar(obs$: any): void {
    obs$.subscribe({
      next: (s: SolicitudAcademica) => {
        this.solicitud = s;
        this.accionMsg = 'Acción realizada con éxito.';
        this.activeForm = '';
        this.form = { tipoSolicitud: '', categoria: '', nivelPrioridad: '', justificacionPrioridad: '', gestorId: '', descripcionSolucion: '', justificacion: '', comentario: '' };
        this.svc.obtenerSeguimientos(this.id).subscribe(seg => this.seguimientos = seg);
      },
      error: (e: any) => { this.error = e?.error?.message ?? 'Error al ejecutar la acción.'; }
    });
  }

  clasificar():        void { this.ejecutar(this.svc.clasificar(this.id, { tipoSolicitud: this.form.tipoSolicitud, categoria: this.form.categoria, nivelPrioridad: this.form.nivelPrioridad, justificacionPrioridad: this.form.justificacionPrioridad })); }
  asignar():           void { this.ejecutar(this.svc.asignarGestor(this.id, { gestorId: this.form.gestorId })); }
  registrarSolucion(): void { this.ejecutar(this.svc.registrarSolucion(this.id, { descripcionSolucion: this.form.descripcionSolucion })); }
  cerrar():            void { this.ejecutar(this.svc.cerrar(this.id, this.form.justificacion)); }
  rechazar():          void { this.ejecutar(this.svc.rechazar(this.id, { comentario: this.form.comentario })); }
  cancelar():          void { this.ejecutar(this.svc.cancelar(this.id, { comentario: this.form.comentario })); }
  recalcularPrioridad(): void { this.ejecutar(this.svc.recalcularPrioridad(this.id)); }

  generarResumenIA(): void {
    this.loadingIA = true;
    this.resumenIA = '';
    this.svc.generarResumenIA(this.id).subscribe({
      next: r => { this.resumenIA = r.resumen; this.loadingIA = false; },
      error: () => { this.resumenIA = 'No se pudo generar el resumen.'; this.loadingIA = false; }
    });
  }

  formatTipo(tipo?: string):       string { return formatEnum(tipo); }
  estadoClass(e?: string):         string { return (e ?? '').toLowerCase(); }
  prioridadClass(p?: string):      string { return (p ?? '').toLowerCase(); }

  get esTerminal():      boolean { return ['CERRADA','RECHAZADA','CANCELADA'].includes(this.solicitud?.estado ?? ''); }
  get puedeClasificar(): boolean { return this.auth.isGestorOrAdmin() && this.solicitud?.estado === 'REGISTRADA'; }
  get puedeAsignar():    boolean { return this.auth.isGestorOrAdmin() && this.solicitud?.estado === 'CLASIFICADA'; }
  get puedeSolucion():   boolean { return this.auth.isGestorOrAdmin() && this.solicitud?.estado === 'EN_ATENCION'; }
  get puedeCerrar():     boolean { return this.auth.isGestorOrAdmin() && this.solicitud?.estado === 'ATENDIDA'; }
  get puedeRechazar():   boolean { return this.auth.isGestorOrAdmin() && this.solicitud?.estado === 'CLASIFICADA'; }
  get puedeCancelar():   boolean { return ['REGISTRADA','EN_ATENCION'].includes(this.solicitud?.estado ?? ''); }
  get puedeRecalcular(): boolean { return this.auth.isGestorOrAdmin() && !this.esTerminal; }
}
