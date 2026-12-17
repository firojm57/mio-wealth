export interface User {
  userId: string;
}

export interface UserProfile {
  firstName: string;
  middleName?: string;
  lastName: string;
  email: string;
  mobile?: string;
  userId?: string;
}

export interface LoginRequest {
  userId: string;
  password?: string;
}

export interface AuthResponse {
  userId: string;
  userProfile: UserProfile;
}

export interface UserRegisterRequest {
  userId: string;
  password?: string;
  firstName: string;
  middleName?: string;
  lastName: string;
  email: string;
  mobile?: string;
  consent: boolean;
}
