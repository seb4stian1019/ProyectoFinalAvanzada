import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from './components/navbar/navbar.component';
import { CommonModule } from '@angular/common';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, NavbarComponent, CommonModule],
  template: `
    <app-navbar *ngIf="auth.isAuthenticated()"></app-navbar>
    <div [class.with-navbar]="auth.isAuthenticated()">
      <router-outlet></router-outlet>
    </div>
  `,
  styles: [`
    .with-navbar { padding-top: 64px; }
  `]
})
export class AppComponent {
  constructor(public auth: AuthService) {}
}
