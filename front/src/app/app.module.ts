import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { CommonModule } from '@angular/common';
import { AppRoutingModule } from './app-routing.module';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { TokenInterceptor } from './interceptors/token.interceptor';
import { AppComponent } from './app.component';
import { LoginComponent } from './login/login.component';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard.component';
import { AdminHomeComponent } from './admin-dashboard/admin-home/admin-home.component';
import { EnseignantDashboardComponent } from './enseignant-dashboard/enseignant-dashboard.component';
import { EnseignantHomeComponent } from './enseignant-dashboard/enseignant-home/enseignant-home.component';
import { ParentDashboardComponent } from './parent-dashboard/parent-dashboard.component';
import { HeaderComponent } from './components/header/header.component';
import { FooterComponent } from './components/footer/footer.component';
import { ToastComponent } from './components/toast/toast.component';
import { LoadingSpinnerComponent } from './components/loading-spinner/loading-spinner.component';
import { HomeComponent } from './home/home.component';
import { AboutComponent } from './about/about.component';

import { ParentComponent } from './pages/parents/parent/parent.component';
import { EnseignantComponent } from './pages/enseignants/enseignant/enseignant.component';
import { EleveComponent } from './pages/eleves/eleve/eleve.component';
import { MatiereComponent } from './pages/matieres/matiere/matiere.component';
import { EmploiTempsComponent } from './pages/emploi-temps/emploi-temps.component';
import { ClasseComponent } from './pages/classes/classe/classe.component';
import { RendezVousComponent } from './rendez-vous/rendez-vous.component';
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
import { EleveDetailComponent } from './pages/eleves/eleve-detail/eleve-detail.component';
import { ParentDevoirsComponent } from './pages/parent-devoirs/parent-devoirs.component';
import { ParentRendezVousComponent } from './pages/parent-rendezvous/parent-rendezvous.component';
import { ProfileModalComponent } from './components/profile-modal/profile-modal.component';
import { TravauxDemandesComponent } from './pages/travaux-demandes/travaux-demandes.component';
import { ContactComponent } from './contact/contact.component';
import { PaiementsComponent } from './pages/paiements/paiements.component';
import { FacturesComponent } from './pages/factures/factures.component';


@NgModule({
  declarations: [
    AppComponent,
    LoginComponent,
    AdminDashboardComponent,
    AdminHomeComponent,
    EnseignantDashboardComponent,
    EnseignantHomeComponent,
    ParentDashboardComponent,
    HeaderComponent,
    FooterComponent,
    ToastComponent,
    LoadingSpinnerComponent,
    HomeComponent,
    AboutComponent,
    ParentComponent,
    EnseignantComponent,
    EleveComponent,
    MatiereComponent,
    EmploiTempsComponent,
    ClasseComponent,
    RendezVousComponent,
    PageClasseComponent,
    NotesComponent,
    AbsencesComponent,
    DevoirsComponent,
    MessagesComponent,
    StatsComponent,
    AnnoncesComponent,
    RendezVousAdminComponent,
    ForgotPasswordComponent,
    ResetPasswordComponent,
    EleveDetailComponent,
    ParentDevoirsComponent,
    ParentRendezVousComponent,
    TravauxDemandesComponent,
    ProfileModalComponent,
    ContactComponent,
    PaiementsComponent,
    FacturesComponent
  ],
  imports: [
    BrowserModule,
    CommonModule,
    AppRoutingModule,
    FormsModule,
    ReactiveFormsModule,
    HttpClientModule
  ],
  providers: [
    { provide: HTTP_INTERCEPTORS, useClass: TokenInterceptor, multi: true }
  ],
  bootstrap: [AppComponent]
})
export class AppModule {}
