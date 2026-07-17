import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges } from '@angular/core';
import { ProfileData, ProfileService } from '../../services/profile.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-profile-modal',
  templateUrl: './profile-modal.component.html',
  styleUrls: ['./profile-modal.component.css']
})
export class ProfileModalComponent implements OnInit, OnChanges {
  @Input() visible = false;
  @Output() visibleChange = new EventEmitter<boolean>();
  @Output() profileUpdated = new EventEmitter<ProfileData>();

  profile: ProfileData = { id: 0, nom: '', prenom: '', email: '', telephone: '', role: '', photoUrl: '' };
  editMode = false;
  editData: Partial<ProfileData> = {};
  changePasswordMode = false;
  oldPassword = '';
  newPassword = '';
  confirmPassword = '';

  loading = false;
  saving = false;
  savingPhoto = false;
  successMsg = '';
  errorMsg = '';
  passwordSuccessMsg = '';
  passwordErrorMsg = '';

  previewUrl = '';

  constructor(
    private profileService: ProfileService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    console.log('🚀 ProfileModal ngOnInit');
    this.loadProfile();
  }

  ngOnChanges(changes: SimpleChanges): void {
    console.log('🔄 ProfileModal ngOnChanges:', changes);
    if (changes['visible']?.currentValue === true) {
      console.log('👁️ Modal devient visible, chargement du profil...');
      this.loadProfile();
      this.editMode = false;
      this.changePasswordMode = false;
      this.clearMessages();
    }
  }

  loadProfile(): void {
    console.log('═══════════════════════════════════════');
    console.log('📡 [ProfileModal] Appel GET /auth/me...');
    console.log('🔑 [ProfileModal] Token présent:', !!localStorage.getItem('accessToken'));
    console.log('📍 [ProfileModal] API URL:', 'http://localhost:8084/api/v1/auth/me');
    
    const token = localStorage.getItem('accessToken');
    if (token) {
      console.log('🎫 [ProfileModal] Token (30 premiers chars):', token.substring(0, 30) + '...');
    }
    
    this.loading = true;
    this.profileService.getMe().subscribe({
      next: (data) => {
        console.log('✅ [ProfileModal] Profil reçu:', data);
        console.log('📋 [ProfileModal] Détails:', {
          id: data.id,
          nom: data.nom,
          prenom: data.prenom,
          email: data.email,
          telephone: data.telephone,
          role: data.role,
          photoUrl: data.photoUrl
        });
        this.profile = data;
        this.previewUrl = data.photoUrl ? this.profileService.getPhotoFullUrl(data.photoUrl) : '';
        console.log('🖼️ [ProfileModal] Photo URL:', this.previewUrl);
        this.loading = false;
        console.log('═══════════════════════════════════════');
      },
      error: (err) => {
        console.error('═══════════════════════════════════════');
        console.error('❌ [ProfileModal] Erreur chargement profil');
        console.error('📊 [ProfileModal] Status:', err.status);
        console.error('💬 [ProfileModal] Message:', err.message);
        console.error('📦 [ProfileModal] Error complet:', err);
        console.error('🔍 [ProfileModal] Error body:', err.error);
        console.error('═══════════════════════════════════════');
        this.loading = false;
      }
    });
  }

  get initials(): string {
    return `${(this.profile.prenom || '').charAt(0)}${(this.profile.nom || '').charAt(0)}`.toUpperCase() || '?';
  }

  get roleLabel(): string {
    const r = (this.profile.role || '').toUpperCase();
    if (r === 'ENSEIGNANT') return 'Enseignant(e)';
    if (r === 'PARENT')     return 'Parent d\'élève';
    if (r === 'ADMIN')      return 'Administrateur';
    return r;
  }

  startEdit(): void {
    this.editData = {
      nom:       this.profile.nom,
      prenom:    this.profile.prenom,
      telephone: this.profile.telephone
    };
    this.editMode = true;
    this.clearMessages();
  }

  cancelEdit(): void {
    this.editMode = false;
    this.clearMessages();
  }

  saveEdit(): void {
    if (!this.editData.nom?.trim() || !this.editData.prenom?.trim()) {
      this.errorMsg = 'Nom et prénom sont obligatoires.';
      return;
    }
    this.saving = true;
    this.clearMessages();
    this.profileService.updateMe(this.editData).subscribe({
      next: (updated) => {
        this.profile = updated;
        this.saving = false;
        this.editMode = false;
        this.successMsg = 'Profil mis à jour avec succès.';
        // Mettre à jour localStorage avec toutes les données
        localStorage.setItem('nom', updated.nom || '');
        localStorage.setItem('prenom', updated.prenom || '');
        localStorage.setItem('email', updated.email || '');
        localStorage.setItem('telephone', updated.telephone || '');
        if (updated.photoUrl) {
          localStorage.setItem('photoUrl', updated.photoUrl);
        }
        this.profileUpdated.emit(updated);
        setTimeout(() => this.successMsg = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.errorMsg = err?.error?.message || 'Erreur lors de la mise à jour.';
      }
    });
  }

  onPhotoChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    // Prévisualisation immédiate
    const reader = new FileReader();
    reader.onload = (e) => { this.previewUrl = e.target?.result as string; };
    reader.readAsDataURL(file);

    // Upload
    this.savingPhoto = true;
    this.profileService.uploadPhoto(file).subscribe({
      next: (res) => {
        this.profile.photoUrl = res.photoUrl;
        this.previewUrl = this.profileService.getPhotoFullUrl(res.photoUrl);
        this.savingPhoto = false;
        this.successMsg = 'Photo mise à jour.';
        // Mettre à jour localStorage
        localStorage.setItem('photoUrl', res.photoUrl);
        this.profileUpdated.emit(this.profile);
        setTimeout(() => this.successMsg = '', 3000);
      },
      error: () => {
        this.savingPhoto = false;
        this.errorMsg = 'Erreur lors de l\'upload de la photo.';
      }
    });
  }

  startChangePassword(): void {
    this.changePasswordMode = true;
    this.oldPassword = '';
    this.newPassword = '';
    this.confirmPassword = '';
    this.clearMessages();
  }

  cancelChangePassword(): void {
    this.changePasswordMode = false;
    this.clearMessages();
  }

  savePassword(): void {
    if (!this.oldPassword || !this.newPassword || !this.confirmPassword) {
      this.passwordErrorMsg = 'Tous les champs sont obligatoires.';
      return;
    }
    if (this.newPassword.length < 8) {
      this.passwordErrorMsg = 'Le nouveau mot de passe doit contenir au moins 8 caractères.';
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.passwordErrorMsg = 'Les mots de passe ne correspondent pas.';
      return;
    }
    this.saving = true;
    this.clearMessages();
    this.authService.changePassword(this.oldPassword, this.newPassword).subscribe({
      next: () => {
        this.saving = false;
        this.changePasswordMode = false;
        this.passwordSuccessMsg = 'Mot de passe modifié avec succès.';
        setTimeout(() => this.passwordSuccessMsg = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.passwordErrorMsg = err?.error?.message || 'Erreur lors du changement de mot de passe.';
      }
    });
  }

  close(): void {
    this.visible = false;
    this.visibleChange.emit(false);
    this.editMode = false;
    this.changePasswordMode = false;
    this.clearMessages();
  }

  private clearMessages(): void {
    this.successMsg = '';
    this.errorMsg = '';
    this.passwordSuccessMsg = '';
    this.passwordErrorMsg = '';
  }
}
