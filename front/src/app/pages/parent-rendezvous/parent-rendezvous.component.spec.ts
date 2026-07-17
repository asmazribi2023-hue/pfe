import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ParentRendezVousComponent } from './parent-rendezvous.component';

describe('ParentRendezVousComponent', () => {
  let component: ParentRendezVousComponent;
  let fixture: ComponentFixture<ParentRendezVousComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ParentRendezVousComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ParentRendezVousComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
