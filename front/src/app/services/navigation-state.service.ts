import { Injectable } from '@angular/core';

export interface PrefillParent {
  nom: string;
  prenom: string;
  email: string;
  telephone?: string;
}

@Injectable({ providedIn: 'root' })
export class NavigationStateService {
  private _prefillParent: PrefillParent | null = null;

  setPrefillParent(data: PrefillParent): void {
    this._prefillParent = data;
  }

  getPrefillParent(): PrefillParent | null {
    const data = this._prefillParent;
    this._prefillParent = null; // consommé une seule fois
    return data;
  }

  hasPrefillParent(): boolean {
    return this._prefillParent !== null;
  }
}
