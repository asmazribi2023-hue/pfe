import { Component } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent {
  authForm: FormGroup;
  errorMessage = '';
  loading = false;
  showPassword = false;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {
    this.authForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      motDePasse: ['', [Validators.required]]
    });
  }

  login() {
    if (this.authForm.invalid) {
      this.authForm.markAllAsTouched();
      this.errorMessage = 'Veuillez saisir un email et un mot de passe valides.';
      return;
    }
    this.errorMessage = '';
    this.loading = true;

    // ✅ Vider la session expirée avant de se reconnecter
    this.authService.logout();

    this.authService.login(this.authForm.value).subscribe({
      next: (response) => {
        this.loading = false;
        console.log('[LoginComponent] Login response:', response);
        console.log('[LoginComponent] Token received:', response.token ? response.token.substring(0, 20) + '...' : 'NULL');
        
        // ✅ Stocker la session
        this.authService.storeSession(response);
        
        // ✅ Attendre un tick pour que localStorage soit mis à jour
        setTimeout(() => {
          // Verify token was stored
          const storedToken = localStorage.getItem('accessToken');
          const storedRole = localStorage.getItem('role');
          const storedUserId = localStorage.getItem('userId');
          
          console.log('[LoginComponent] Token stored in localStorage:', storedToken ? storedToken.substring(0, 20) + '...' : 'NULL');
          console.log('[LoginComponent] UserId stored:', storedUserId);
          console.log('[LoginComponent] Role stored:', storedRole);
          
          if (!storedToken || !storedRole) {
            console.error('[LoginComponent] ❌ Session not stored correctly!');
            this.errorMessage = 'Erreur lors de la sauvegarde de la session';
            return;
          }
          
          const role = this.authService.getRole();
          console.log('[LoginComponent] Navigating to dashboard for role:', role);

          if (role === 'ADMIN') {
            console.log('[LoginComponent] → Navigating to /admin-dashboard');
            this.router.navigate(['/admin-dashboard']).then(success => {
              console.log('[LoginComponent] Navigation success:', success);
            }).catch(err => {
              console.error('[LoginComponent] Navigation error:', err);
            });
          } else if (role === 'ENSEIGNANT') {
            console.log('[LoginComponent] → Navigating to /enseignant-dashboard');
            this.router.navigate(['/enseignant-dashboard']).then(success => {
              console.log('[LoginComponent] Navigation success:', success);
            }).catch(err => {
              console.error('[LoginComponent] Navigation error:', err);
            });
          } else if (role === 'PARENT') {
            console.log('[LoginComponent] → Navigating to /parent-dashboard');
            this.router.navigate(['/parent-dashboard']).then(success => {
              console.log('[LoginComponent] Navigation success:', success);
            }).catch(err => {
              console.error('[LoginComponent] Navigation error:', err);
            });
          } else {
            console.log('[LoginComponent] → Navigating to /home (unknown role)');
            this.router.navigate(['/home']);
          }
        }, 100);
      },
      error: (err) => {
        this.loading = false;
        console.log('[LoginComponent] Login error:', err);
        if (err.status === 401 || err.status === 403) {
          this.errorMessage = 'Email ou mot de passe incorrect';
        } else {
          this.errorMessage = 'Erreur serveur, réessayez plus tard';
        }
      }
    });
  }
}
