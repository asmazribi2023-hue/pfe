export interface Note {
  id?: number;
  valeur: number;
  coefficient: number;
  type: string;
  date: string;
  eleve?: any;
  matiere?: any;
}
