import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ContactService } from '../services/contact.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit, OnDestroy {

  currentSlide = 0;
  private timer: any;

  slides = [
    {
      image: 'assets/img/carousel-1.jpg',
      title: 'La Meilleure École Primaire Pour Votre Enfant',
      desc: 'Un environnement sûr et stimulant pour apprendre, grandir et s\'épanouir chaque jour.'
    },
    {
      image: 'assets/img/carousel-2.jpg',
      title: 'Construisons Un Avenir Brillant Pour Votre Enfant',
      desc: 'Des programmes éducatifs complets et adaptés à chaque âge pour un développement optimal.'
    }
  ];

  classes = [
    { img: 'assets/img/classes-1.jpg', nom: 'Arts & Dessin',       age: '6-8 ans',  heure: '8h-10h',  places: '25 élèves' },
    { img: 'assets/img/classes-2.jpg', nom: 'Mathématiques',       age: '8-10 ans', heure: '10h-12h', places: '30 élèves' },
    { img: 'assets/img/classes-3.jpg', nom: 'Sport & Danse',       age: '6-10 ans', heure: '14h-16h', places: '20 élèves' },
    { img: 'assets/img/classes-4.jpg', nom: 'Langue & Expression', age: '7-9 ans',  heure: '9h-11h',  places: '25 élèves' },
    { img: 'assets/img/classes-5.jpg', nom: 'Histoire & Culture',  age: '9-11 ans', heure: '11h-13h', places: '30 élèves' },
    { img: 'assets/img/classes-6.jpg', nom: 'Sciences & Nature',   age: '8-11 ans', heure: '14h-16h', places: '25 élèves' }
  ];

  teachers = [
    { img: 'assets/img/team-1.jpg', nom: 'Marie Dupont',   role: 'Enseignante CP' },
    { img: 'assets/img/team-2.jpg', nom: 'Ahmed Benali',   role: 'Enseignant CE1' },
    { img: 'assets/img/team-3.jpg', nom: 'Sophie Martin',  role: 'Enseignante CE2' }
  ];

  // ── Contact form ──
  contactNom     = '';
  contactEmail   = '';
  contactSujet   = '';
  contactMessage = '';
  contactSending = false;
  contactSuccess = '';
  contactError   = '';

  // ── Newsletter footer ──
  newsletterEmail = '';

  constructor(private router: Router, private contactService: ContactService, private route: ActivatedRoute) {}

  ngOnInit(): void {
    this.timer = setInterval(() => {
      this.currentSlide = (this.currentSlide + 1) % this.slides.length;
    }, 5000);

    // Récupérer l'email depuis les query params (venant de about/classes)
    this.route.queryParams.subscribe(params => {
      if (params['email']) {
        this.contactEmail = params['email'];
        // Scroll vers la section contact
        setTimeout(() => {
          const el = document.getElementById('contact-section');
          if (el) el.scrollIntoView({ behavior: 'smooth' });
        }, 400);
      }
    });
  }

  ngOnDestroy(): void {
    clearInterval(this.timer);
  }

  prevSlide(): void {
    this.currentSlide = (this.currentSlide - 1 + this.slides.length) % this.slides.length;
  }

  nextSlide(): void {
    this.currentSlide = (this.currentSlide + 1) % this.slides.length;
  }

  goToSlide(i: number): void {
    this.currentSlide = i;
  }

  goToLogin(): void {
    this.router.navigate(['/login']);
  }

  goToContactWithEmail(email: string): void {
    if (email && email.trim()) {
      this.contactEmail = email.trim();
    }
    // Scroll vers la section contact
    setTimeout(() => {
      const el = document.getElementById('contact-section');
      if (el) el.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  }

  sendContact(): void {
    if (!this.contactNom.trim() || !this.contactEmail.trim() || !this.contactMessage.trim()) {
      this.contactError = 'Veuillez remplir tous les champs obligatoires.';
      return;
    }
    this.contactSending = true;
    this.contactError   = '';
    this.contactSuccess = '';

    this.contactService.send({
      nom:     this.contactNom.trim(),
      email:   this.contactEmail.trim(),
      sujet:   this.contactSujet.trim() || 'Demande de contact',
      message: this.contactMessage.trim()
    }).subscribe({
      next: () => {
        this.contactSending = false;
        this.contactSuccess = '✅ Message envoyé ! Nous vous répondrons rapidement.';
        this.contactNom = this.contactEmail = this.contactSujet = this.contactMessage = '';
      },
      error: (err) => {
        this.contactSending = false;
        this.contactError = err?.error?.message || '❌ Erreur lors de l\'envoi. Réessayez.';
      }
    });
  }
}
