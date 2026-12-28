import { HttpParams } from '@angular/common/http';

type QueryValue = string | number | boolean | readonly number[] | null | undefined;

/** Builds query parameters and leaves out everything that isn't set. A list becomes a repeated parameter. */
export function queryParams(values: Record<string, QueryValue>): HttpParams {
  let params = new HttpParams();
  for (const [name, value] of Object.entries(values)) {
    if (value === undefined || value === null || value === '') {
      continue;
    }
    for (const single of Array.isArray(value) ? value : [value]) {
      params = params.append(name, single);
    }
  }
  return params;
}
