import { LabelPipe } from './label.pipe';
import { toIds, toMarketType, toOneOf, toPageIndex } from './route-inputs';

describe('route inputs', () => {
  it('falls back to a valid value when the address is missing or wrong', () => {
    expect(toMarketType('DIGITAL')).toBe('DIGITAL');
    expect(toMarketType(undefined)).toBe('INGAME');
    expect(toMarketType('digital')).toBe('INGAME');

    expect(toPageIndex('3')).toBe(3);
    expect(toPageIndex(undefined)).toBe(0);
    expect(toPageIndex('-1')).toBe(0);
    expect(toPageIndex('1.5')).toBe(0);

    const toStatus = toOneOf(['OPEN', 'CLOSED']);
    expect(toStatus('CLOSED')).toBe('CLOSED');
    expect(toStatus('nonsense')).toBe('OPEN');
  });

  it('reads one, several or no ids', () => {
    expect(toIds('4')).toEqual([4]);
    expect(toIds(['4', '7'])).toEqual([4, 7]);
    expect(toIds(undefined)).toEqual([]);
    expect(toIds(['x', '0', ''])).toEqual([]);
  });
});

describe('LabelPipe', () => {
  it('turns enum values into text', () => {
    const label = new LabelPipe();
    expect(label.transform('PENDING_PAYMENT')).toBe('Pending payment');
    expect(label.transform('INGAMEMANUALTRADE')).toBe('In-game trade');
    expect(label.transform(null)).toBe('');
  });
});
