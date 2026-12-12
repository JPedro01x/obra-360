import type { LicenseUsagePort } from '../application/licensing/LicenseUsagePort';
import { requestApi } from './http';

export const licenseUsageApi: LicenseUsagePort = {
  usage: (signal) => requestApi('/v1/workspace/licenca', { signal }),
};
