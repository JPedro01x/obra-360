import type { PrivacyPort, PrivacyPreference, PublicPrivacyInfo } from '../application/privacy/PrivacyPort';
import { requestApi } from './http';

const preferencesPath = '/v1/privacidade/preferencias';

export const privacyApi: PrivacyPort = {
  publicInfo: (signal) => requestApi<PublicPrivacyInfo>('/v1/privacidade/publico', { signal }),
  read: (signal) => requestApi<PrivacyPreference>(preferencesPath, { signal }),
  save: (preferences) => requestApi<PrivacyPreference>(preferencesPath, {
    method: 'POST',
    body: JSON.stringify(preferences),
  }),
};
