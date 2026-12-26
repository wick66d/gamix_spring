import { Uuid } from './common.model';

export interface AuthResponse {
  userId: Uuid;
  username: string;
  email: string;
  roles: string[];
}
