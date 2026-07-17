export interface EmploiTemps {
  id?: number;
  jour: string;
  heureDebut: string;
  heureFin: string;
  matiere: string;

  classeId: number | null;   // ✅ IMPORTANT
}
