export interface PrivacyPreference {
  versao: string;
  aceitou: boolean;
  marketing: boolean;
}

export interface PublicPrivacyInfo {
  email: string;
  empresa: string;
  cnpj: string;
  endereco: string;
}

export interface PrivacyPort {
  publicInfo(signal: AbortSignal): Promise<PublicPrivacyInfo>;
  read(signal: AbortSignal): Promise<PrivacyPreference>;
  save(preferences: PrivacyPreference): Promise<PrivacyPreference>;
}
