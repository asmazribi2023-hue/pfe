import { User } from './user.model';

export interface Enseignant extends User {
  specialite?: string;
  matricule?: string;
  grade?: string;
}
