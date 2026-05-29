import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { SolicitudService } from '../../../services/solicitud.service';
import { AuthService } from '../../../services/auth.service';
import { MEDIOS_INGRESO } from '../../../models/models';

@Component({
  selector: 'app-solicitud-crear',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './solicitud-crear.component.html',
  styleUrl: './solicitud-crear.component.scss'
})
export class SolicitudCrearComponent {
  descripcion = '';
  medioIngreso = 'WEB';
  error = '';
  loading = false;

  medios = MEDIOS_INGRESO;

  constructor(
    private svc: SolicitudService,
    private auth: AuthService,
    private router: Router
  ) {}

  crear(): void {
    if (!this.descripcion) {
      this.error = 'La descripción es obligatoria.';
      return;
    }
    this.error = '';
    this.loading = true;

    const usuario = this.auth.getCurrentUser();
    this.svc.crear({
      descripcion: this.descripcion,
      medioIngreso: this.medioIngreso,
      solicitanteId: usuario?.usuarioId ?? ''
    }).subscribe({
      next: s => this.router.navigate(['/solicitudes', s.id]),
      error: () => { this.error = 'Error al crear la solicitud.'; this.loading = false; }
    });
  }

  cancelar(): void {
    this.router.navigate(['/solicitudes']);
  }
}
