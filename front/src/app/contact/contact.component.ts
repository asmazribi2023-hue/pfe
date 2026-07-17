import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ContactService } from '../services/contact.service';

@Component({
  selector: 'app-contact',
  templateUrl: './contact.component.html',
  styleUrls: ['./contact.component.css']
})
export class ContactComponent implements OnInit {

  // ── Galerie footer ──
  classes = [
    { img: 'assets/img/classes-1.jpg', nom: 'Arts & Dessin'       },
    { img: 'assets/img/classes-2.jpg', nom: 'Mathématiques'       },
    { img: 'assets/img/classes-3.jpg', nom: 'Sport & Danse'       },
    { img: 'assets/img/classes-4.jpg', nom: 'Langue & Expression' },
    { img: 'assets/img/classes-5.jpg', nom: 'Histoire & Culture'  },
    { img: 'assets/img/classes-6.jpg', nom: 'Sciences & Nature'   }
  ];

  // ── Newsletter footer ──
  newsletterEmail = '';

  // ── Champs du formulaire ──
  contactNom     = '';
  contactEmail   = '';
  contactSujet   = '';
  contactMessage = '';

  // ── États de l'envoi ──
  contactSending = false;
  contactSuccess = '';
  contactError   = '';

  constructor(
    private contactService: ContactService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    // Récupérer l'email depuis les query params (ex: ?email=xxx@xx.com)
    this.route.queryParams.subscribe(params => {
      if (params['email']) {
        this.contactEmail = params['email'];
        setTimeout(() => {
          const el = document.getElementById('contact-section');
          if (el) el.scrollIntoView({ behavior: 'smooth' });
        }, 400);
      }
    });
  }

  // ── Navigation ──
  goToLogin(): void {
    this.router.navigate(['/login']);
  }

  // ── Newsletter : pré-remplit l'email et scrolle vers le formulaire ──
  goToContactWithEmail(email: string): void {
    if (email && email.trim()) {
      this.contactEmail = email.trim();
      this.newsletterEmail = '';
    }
    setTimeout(() => {
      const el = document.getElementById('contact-section');
      if (el) el.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  }

  // ── Envoi du formulaire ──
  sendContact(): void {
    if (
      !this.contactNom.trim()   ||
      !this.contactEmail.trim() ||
      !this.contactMessage.trim()
    ) {
      this.contactError   = 'Veuillez remplir tous les champs obligatoires.';
      this.contactSuccess = '';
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
        this.contactNom     = '';
        this.contactEmail   = '';
        this.contactSujet   = '';
        this.contactMessage = '';
      },
      error: (err) => {
        this.contactSending = false;
        this.contactError   = err?.error?.message || '❌ Erreur lors de l\'envoi. Réessayez.';
      }
    });
  }
}
