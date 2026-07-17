import { TestBed } from '@angular/core/testing';

import { EmploiTempsService } from './emploi-temps.service';

describe('EmploiTempsService', () => {
  let service: EmploiTempsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(EmploiTempsService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
