import { Component } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-about',
  templateUrl: './about.component.html',
  styleUrls: ['./about.component.css']
})
export class AboutComponent {

  classes = [
    { img: 'assets/img/classes-1.jpg', nom: 'Arts & Dessin',       age: '6-8 ans',  heure: '8h-10h',  places: '25 élèves' },
    { img: 'assets/img/classes-2.jpg', nom: 'Mathématiques',       age: '8-10 ans', heure: '10h-12h', places: '30 élèves' },
    { img: 'assets/img/classes-3.jpg', nom: 'Sport & Danse',       age: '6-10 ans', heure: '14h-16h', places: '20 élèves' },
    { img: 'assets/img/classes-4.jpg', nom: 'Langue & Expression', age: '7-9 ans',  heure: '9h-11h',  places: '25 élèves' },
    { img: 'assets/img/classes-5.jpg', nom: 'Histoire & Culture',  age: '9-11 ans', heure: '11h-13h', places: '30 élèves' },
    { img: 'assets/img/classes-6.jpg', nom: 'Sciences & Nature',   age: '8-11 ans', heure: '14h-16h', places: '25 élèves' }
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

  goToContactWithEmail(email: string): void {
    this.router.navigate(['/home'], { queryParams: { email: email.trim() }, fragment: 'contact-section' });
  }
}
