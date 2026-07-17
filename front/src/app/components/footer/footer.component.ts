import { Component } from '@angular/core';

@Component({
  selector: 'app-footer',
  templateUrl: './footer.component.html'
})
export class FooterComponent {
  year = new Date().getFullYear();

  // Contact
  contact = {
    adresse: 'Sidi Henri, Tunisie',
    phone: '+216 12 345 678',
    email: 'ecole@gmail.com'
  };

  // Liens rapides
  links = [
    { name: 'Accueil', url: '/' },
    { name: 'À propos', url: '/about' },
    { name: 'Classes', url: '/classes' },
    { name: 'Contact', url: '/contact' }
  ];

  // Réseaux sociaux
  socials = [
    { icon: 'fab fa-facebook-f', link: '#' },
    { icon: 'fab fa-youtube', link: '#' },
    { icon: 'fab fa-instagram', link: '#' },
    { icon: 'fab fa-linkedin-in', link: '#' }
  ];

  // Galerie
  gallery = [
    'assets/img/classes-1.jpg',
    'assets/img/classes-2.jpg',
    'assets/img/classes-3.jpg',
    'assets/img/classes-4.jpg',
    'assets/img/classes-5.jpg',
    'assets/img/classes-6.jpg'
  ];

  // Newsletter
  email: string = '';

  subscribe() {
    if (this.email) {
      alert('Inscription réussie : ' + this.email);
      this.email = '';
    } else {
      alert('Veuillez entrer un email');
    }
  }
}
