import { Pipe, PipeTransform } from '@angular/core';

const SPECIAL: Record<string, string> = {
  INGAME: 'In-game',
  INGAMEMANUALTRADE: 'In-game trade',
  AUTODELIVERY: 'Auto delivery',
  ACCOUNT: 'Accounts',
  SERVICE: 'Services',
  TOPUPS: 'Top-ups',
  GIFTCARDS: 'Gift cards',
  EXTERNAL: 'Card',
  SELLER_CONTESTED: 'Contested by the seller',
  RESOLVED_BUYER: 'Decided for the buyer',
  RESOLVED_SELLER: 'Decided for the seller',
};

/** Shows a backend enum as text: PENDING_PAYMENT becomes "Pending payment". */
@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (!value) {
      return '';
    }
    const text = value.toLowerCase().replaceAll('_', ' ');
    return SPECIAL[value] ?? text.charAt(0).toUpperCase() + text.slice(1);
  }
}
