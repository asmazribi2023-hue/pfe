import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { AboutComponent } from './about/about.component';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard.component';
import { AdminHomeComponent } from './admin-dashboard/admin-home/admin-home.component';
import { EnseignantDashboardComponent } from './enseignant-dashboard/enseignant-dashboard.component';
import { EnseignantHomeComponent } from './enseignant-dashboard/enseignant-home/enseignant-home.component';
import { ParentDashboardComponent } from './parent-dashboard/parent-dashboard.component';
import { ParentComponent } from './pages/parents/parent/parent.component';
import { EnseignantComponent } from './pages/enseignants/enseignant/enseignant.component';
import { MatiereComponent } from './pages/matieres/matiere/matiere.component';
import { EleveComponent } from './pages/eleves/eleve/eleve.component';
import { EmploiTempsComponent } from './pages/emploi-temps/emploi-temps.component';
import { ClasseComponent } from './pages/classes/classe/classe.component';
import { PageClasseComponent } from './page-classe/page-classe.component';
import { NotesComponent } from './pages/notes/notes.component';
import { AbsencesComponent } from './pages/absences/absences.component';
import { DevoirsComponent } from './pages/devoirs/devoirs.component';
import { MessagesComponent } from './pages/messages/messages.component';
import { StatsComponent } from './pages/stats/stats.component';
import { AnnoncesComponent } from './pages/annonces/annonces.component';
import { RendezVousAdminComponent } from './pages/rendez-vous-admin/rendez-vous-admin.component';
import { ForgotPasswordComponent } from './forgot-password/forgot-password.component';
import { ResetPasswordComponent } from './reset-password/reset-password.component';
import { AuthGuard } from './guards/auth.guard';
import { EleveDetailComponent } from './pages/eleves/eleve-detail/eleve-detail.component';
import { ParentDevoirsComponent } from './pages/parent-devoirs/parent-devoirs.component';
import { ParentRendezVousComponent } from './pages/parent-rendezvous/parent-rendezvous.component';
import { TravauxDemandesComponent } from './pages/travaux-demandes/travaux-demandes.component';
import { ContactComponent } from './contact/contact.component';
import { PaiementsComponent } from './pages/paiements/paiements.component';
import { FacturesComponent } from './pages/factures/factures.component';

const routes: Routes = [
  { path: '',                     component: HomeComponent },
  { path: 'home',                 component: HomeComponent },
  { path: 'contact', component: ContactComponent },
  { path: 'login',                component: LoginComponent },
  { path: 'about',                component: AboutComponent },
  { path: 'page-classe',          component: PageClasseComponent },
  { path: 'classes',              redirectTo: 'page-classe', pathMatch: 'full' },
  { path: 'teachers',             redirectTo: 'about', pathMatch: 'full' },
  { path: 'espaceparent',         redirectTo: 'login', pathMatch: 'full' },
  { path: 'ajoutparent',          redirectTo: 'inscription', pathMatch: 'full' },
  { path: 'ajoutenseignant',      redirectTo: 'inscription', pathMatch: 'full' },
  { path: 'ajoutensenseignant',   redirectTo: 'inscription', pathMatch: 'full' },
  { path: 'enseignants',          redirectTo: 'inscription', pathMatch: 'full' },
  { path: 'rendez-vous',          redirectTo: 'login', pathMatch: 'full' },
  { path: 'forgot-password',      component: ForgotPasswordComponent },
  { path: 'reset-password',       component: ResetPasswordComponent },
  { path: 'admin/dashboard',      redirectTo: '/admin-dashboard',      pathMatch: 'full' },
  { path: 'enseignant/dashboard', redirectTo: '/enseignant-dashboard', pathMatch: 'full' },
  { path: 'parent/dashboard',     redirectTo: '/parent-dashboard',     pathMatch: 'full' },

  {
    path: 'enseignant/devoirs',
    component: DevoirsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ENSEIGNANT'] }
  },
  {
    path: 'parent/devoirs',
    component: ParentDevoirsComponent,
    canActivate: [AuthGuard],
    data: { roles: ['PARENT'] }
  },
  {
    path: 'messages',
    component: MessagesComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN', 'ENSEIGNANT', 'PARENT'] }
  },
  {
    path: 'annonces',
    component: AnnoncesComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN', 'ENSEIGNANT', 'PARENT'] }
  },
  {
    path: 'parent/rendezvous',
    component: ParentRendezVousComponent,
    canActivate: [AuthGuard],
    data: { roles: ['PARENT'] }
  },
  {
    path: 'enseignant/rendezvous',
    component: RendezVousAdminComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ENSEIGNANT', 'ADMIN'] }
  },

  // ── ADMIN DASHBOARD ──────────────────────────────────────────
  {
    path: 'admin-dashboard',
    component: AdminDashboardComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN'] },
    children: [
      { path: '',           redirectTo: 'home', pathMatch: 'full' },
      { path: 'home',       component: AdminHomeComponent },
      { path: 'parent',     component: ParentComponent },
      { path: 'enseignant', component: EnseignantComponent },
      { path: 'eleve',      component: EleveComponent },
      { path: 'eleve/:id',  component: EleveDetailComponent },
      { path: 'matiere',    component: MatiereComponent },
      { path: 'emploi',     component: EmploiTempsComponent },
      { path: 'classe',     component: ClasseComponent },
      { path: 'rendez-vous',component: RendezVousAdminComponent },
      { path: 'rendezvous', component: RendezVousAdminComponent },
      { path: 'page-classe',component: PageClasseComponent },
      { path: 'notes',      component: NotesComponent },
      { path: 'absences',   component: AbsencesComponent },
      { path: 'devoirs',    component: DevoirsComponent },
      { path: 'travaux-demandes', component: TravauxDemandesComponent },
      { path: 'factures',   component: FacturesComponent },
      { path: 'paiements',  component: PaiementsComponent },
      { path: 'messages',   component: MessagesComponent },
      { path: 'stats',      component: StatsComponent },
      { path: 'annonces',   component: AnnoncesComponent },
    ]
  },

  // ── ENSEIGNANT DASHBOARD ──────────────────────────────────────
  {
    path: 'enseignant-dashboard',
    component: EnseignantDashboardComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ENSEIGNANT'] },
    children: [
      { path: '',            redirectTo: 'home', pathMatch: 'full' },
      { path: 'home',        component: EnseignantHomeComponent },
      { path: 'emploi',      component: EmploiTempsComponent },
      { path: 'absences',    component: AbsencesComponent },
      { path: 'notes',       component: NotesComponent },
      { path: 'devoirs',     component: DevoirsComponent },
      { path: 'travaux-demandes', component: TravauxDemandesComponent },
      { path: 'messages',    component: MessagesComponent },
      { path: 'annonces',    component: AnnoncesComponent },
      { path: 'rendezvous',  component: RendezVousAdminComponent },
      { path: 'rendez-vous', component: RendezVousAdminComponent },
    ]
  },

  // ── PARENT DASHBOARD ─────────────────────────────────────────
  {
    path: 'parent-dashboard',
    component: ParentDashboardComponent,
    canActivate: [AuthGuard],
    data: { roles: ['PARENT'] },
    // ✅ ParentDashboardComponent est le shell — pas besoin de children
    // si tout le contenu est déjà dans le composant lui-même
  },

  { path: '**', redirectTo: 'home' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes, {
    scrollPositionRestoration: 'enabled',
    anchorScrolling: 'enabled'
  })],
  exports: [RouterModule]
})
export class AppRoutingModule {}
