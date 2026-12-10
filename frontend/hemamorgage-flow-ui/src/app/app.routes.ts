import { Routes } from '@angular/router';
import { LoginComponent } from './components/login/login.component';
import { LoanWorkspaceComponent } from './components/loan-workspace/loan-workspace.component';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: 'workspace',
    component: LoanWorkspaceComponent,
    canActivate: [authGuard]
  },
  { path: '', redirectTo: '/workspace', pathMatch: 'full' },
  { path: '**', redirectTo: '/workspace' }
];