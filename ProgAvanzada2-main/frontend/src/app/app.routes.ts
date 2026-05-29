import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';
import { LoginComponent } from './components/login/login.component';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { SolicitudListaComponent } from './components/solicitudes/solicitud-lista/solicitud-lista.component';
import { SolicitudCrearComponent } from './components/solicitudes/solicitud-crear/solicitud-crear.component';
import { SolicitudDetalleComponent } from './components/solicitudes/solicitud-detalle/solicitud-detalle.component';
import { UsuariosComponent } from './components/admin/usuarios/usuarios.component';

export const routes: Routes = [
  { path: '',                   redirectTo: '/dashboard', pathMatch: 'full' },
  { path: 'login',              component: LoginComponent },
  { path: 'dashboard',          component: DashboardComponent,        canActivate: [authGuard] },
  { path: 'solicitudes',        component: SolicitudListaComponent,    canActivate: [authGuard] },
  { path: 'solicitudes/nueva',  component: SolicitudCrearComponent,    canActivate: [authGuard] },
  { path: 'solicitudes/:id',    component: SolicitudDetalleComponent,  canActivate: [authGuard] },
  { path: 'admin/usuarios',     component: UsuariosComponent,          canActivate: [authGuard] },
  { path: '**',                 redirectTo: '/dashboard' }
];
