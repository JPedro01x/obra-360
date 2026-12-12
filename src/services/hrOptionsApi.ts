import type { HrOptionsPort } from '../application/hr/HrOptionsPort';
import { requestApi } from './http';

export const hrOptionsApi: HrOptionsPort = {
  list: (source, query, context, signal) => {
    const params = new URLSearchParams({ q: query });
    if (context?.value) params.set(context.param, context.value);
    return requestApi(`/v1/workspace/rh/opcoes/${source}?${params}`, { signal });
  },
};
