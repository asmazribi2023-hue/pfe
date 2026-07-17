export interface AuthenticationResponse {
  token: string;
  tokenType: string;
  email: string;
  nom: string;
  prenom: string;
  role: string;
  userId: number;
}
