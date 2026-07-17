import { Component } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-page-classe',
  templateUrl: './page-classe.component.html',
  styleUrls: ['./page-classe.component.css']
})
export class PageClasseComponent {

  classes = [
    { img: 'assets/img/classes-1.jpg', nom: 'Arts & Dessin',       age: '6-8 ans',  heure: '8h-10h',  places: '25 élèves', desc: 'Développez la créativité et l\'expression artistique de votre enfant.' },
    { img: 'assets/img/classes-2.jpg', nom: 'Mathématiques',       age: '8-10 ans', heure: '10h-12h', places: '30 élèves', desc: 'Apprentissage des bases mathématiques de façon ludique et interactive.' },
    { img: 'assets/img/classes-3.jpg', nom: 'Sport & Danse',       age: '6-10 ans', heure: '14h-16h', places: '20 élèves', desc: 'Activités physiques pour un développement sain et équilibré.' },
    { img: 'assets/img/classes-4.jpg', nom: 'Langue & Expression', age: '7-9 ans',  heure: '9h-11h',  places: '25 élèves', desc: 'Maîtrise de la langue française et développement de l\'expression orale.' },
    { img: 'assets/img/classes-5.jpg', nom: 'Histoire & Culture',  age: '9-11 ans', heure: '11h-13h', places: '30 élèves', desc: 'Découverte de l\'histoire et des cultures du monde.' },
    { img: 'assets/img/classes-6.jpg', nom: 'Sciences & Nature',   age: '8-11 ans', heure: '14h-16h', places: '25 élèves', desc: 'Exploration scientifique et découverte du monde naturel.' }
  ];

  teachers = [
    { img: 'assets/img/team-1.jpg', nom: 'Marie Dupont',  role: 'Enseignante CP'  },
    { img: 'assets/img/team-2.jpg', nom: 'Ahmed Benali',  role: 'Enseignant CE1'  },
    { img: 'assets/img/team-3.jpg', nom: 'Sophie Martin', role: 'Enseignante CE2' }
  ];

  newsletterEmail = '';

  constructor(private router: Router) {}

  goToLogin(): void {
    this.router.navigate(['/login']);
  }

  goToContact(): void {
    this.router.navigate(['/home'], { fragment: 'contact-section' });
  }

  goToContactWithEmail(email: string): void {
    this.router.navigate(['/home'], { queryParams: { email: email.trim() }, fragment: 'contact-section' });
  }
}
