/** java.util.UUID */
export type Uuid = string;

/** java.time.Instant, sent as text like "2026-12-26T10:00:00Z" */
export type Instant = string;

export type Currency = 'EUR' | 'USD';

/** The parts of Spring's Page that the app uses. `number` is the page index and starts at 0. */
export interface Page<T> {
  content: T[];
  number: number;
  size: number;
  numberOfElements: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

/** Spring's Pageable. `sort` looks like "price,asc". */
export interface PageQuery {
  page?: number;
  size?: number;
  sort?: string;
}
