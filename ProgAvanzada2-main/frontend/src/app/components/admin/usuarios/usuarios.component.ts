import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UsuarioService, PerfilDTO } from '../../../services/usuario.service';
import { CuentaUsuario, formatEnum } from '../../../models/models';

@Component({
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './usuarios.component.html',
  styleUrl: './usuarios.component.scss'
})
export class UsuariosComponent implements OnInit {
  usuarios: CuentaUsuario[] = [];
  perfiles: PerfilDTO[] = [];
  loading = true;
  showForm = false;
  error = '';
  exito = '';

  form = {
    nombreCompleto: '',
    email: '',
    contrasena: '',
    perfilId: ''
  };

  constructor(private svc: UsuarioService) {}

  ngOnInit(): void {
    this.cargar();
    this.svc.listarPerfiles().subscribe(p => this.perfiles = p);
  }

  cargar(): void {
    this.loading = true;
    this.svc.listar().subscribe({
      next: u => { this.usuarios = u; this.loading = false; },
      error: () => this.loading = false
    });
  }

  crear(): void {
    if (!this.form.email || !this.form.nombreCompleto || !this.form.contrasena || !this.form.perfilId) {
      this.error = 'Todos los campos son obligatorios.';
      return;
    }
    this.error = '';
    this.svc.crear(this.form).subscribe({
      next: () => {
        this.exito = `Usuario "${this.form.nombreCompleto}" creado exitosamente.`;
        this.form = { nombreCompleto: '', email: '', contrasena: '', perfilId: '' };
        this.showForm = false;
        this.cargar();
      },
      error: (e) => {
        this.error = e?.error?.message ?? 'Error al crear el usuario. El email puede ya existir.';
      }
    });
  }

  toggleEstado(u: CuentaUsuario): void {
    this.svc.activarDesactivar(u.id, !u.activo).subscribe({
      next: () => { this.exito = `Usuario ${u.activo ? 'desactivado' : 'activado'}.`; this.cargar(); },
      error: () => { this.error = 'Error al cambiar el estado del usuario.'; }
    });
  }

  formatRol(rol?: string): string { return formatEnum(rol); }
}
