import { MARKET_TYPES, MarketType } from '../core/models/catalog.model';

// The router hands every route and query parameter to a component as text, or as undefined when it is missing.
// These turn that into the type the component works with.

export function toMarketType(value: unknown): MarketType {
  return MARKET_TYPES.find((type) => type === value) ?? 'INGAME';
}

export function toPageIndex(value: unknown): number {
  const page = Number(value);
  return Number.isInteger(page) && page > 0 ? page : 0;
}

/** ?regions=1&regions=2 arrives as a list, ?regions=1 as a single text. */
export function toIds(value: unknown): number[] {
  const values = Array.isArray(value) ? value : [value];
  return values.map(Number).filter((id) => Number.isInteger(id) && id > 0);
}

/** Picks one of the allowed values, or the first one when the address holds something else. */
export function toOneOf<T extends string>(allowed: readonly [T, ...T[]]): (value: unknown) => T {
  return (value) => allowed.find((option) => option === value) ?? allowed[0];
}
