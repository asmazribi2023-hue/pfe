export interface Eleve {
  id?: number;

  nom: string;
  prenom: string;

  dateNaissance: string;
  adresse: string;

  classe?: Classe;
  parent?: Parent;
}

export interface Classe {
  id: number;
  nom: string;
}

export interface Parent {
  id: number;
  nom: string;
  prenom: string;
}
