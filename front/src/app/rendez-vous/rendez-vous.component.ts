import { Component, OnInit } from '@angular/core';
import { RendezVousDTO, RendezVousService } from '../services/rendez-vous.service';
import { EnseignantService } from '../services/enseignant.service';

@Component({
  selector: 'app-rendez-vous',
  templateUrl: './rendez-vous.component.html',
  styleUrls: ['./rendez-vous.component.css']
})
export class RendezVousComponent implements OnInit {
  rendezVous: RendezVousDTO[] = [];
  enseignants: any[] = [];
  form = { enseignantId: null as number | null, date: '', heure: '' };

  constructor(
    private rendezVousService: RendezVousService,
    private enseignantService: EnseignantService
  ) {}

  ngOnInit(): void {
    this.load();
    this.enseignantService.getAll().subscribe(data => this.enseignants = data || []);
  }

  load(): void {
    this.rendezVousService.getAll().subscribe(data => this.rendezVous = data || []);
  }

  submit(): void {
    if (!this.form.enseignantId || !this.form.date || !this.form.heure) return;
    this.rendezVousService.create({
      enseignantId: this.form.enseignantId,
      date: this.form.date,
      heure: this.form.heure
    }).subscribe(() => {
      this.form = { enseignantId: null, date: '', heure: '' };
      this.load();
    });
  }
}
