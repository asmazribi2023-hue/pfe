import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ParentDevoirsComponent } from './parent-devoirs.component';

describe('ParentDevoirsComponent', () => {
  let component: ParentDevoirsComponent;
  let fixture: ComponentFixture<ParentDevoirsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ParentDevoirsComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ParentDevoirsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
