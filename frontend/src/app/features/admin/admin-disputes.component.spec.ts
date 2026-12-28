import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminDisputesComponent } from './admin-disputes.component';

const DISPUTE = { id: 'd1', orderId: 'o1', status: 'SELLER_CONTESTED', reason: 'OTHER' };

const orderThatWas = (deliveredAt: string | null) => ({
  id: 'o1',
  orderStatus: 'DISPUTED',
  currency: 'EUR',
  totalAmount: 20,
  sellerNet: 19,
  commission: 1,
  buyerFee: 0,
  paidAt: '2026-01-01T10:00:00Z',
  deliveredAt,
  orderItem: { listingTitle: '10k gold', listingType: 'INGAMEMANUALTRADE' },
  statusHistory: [],
});

/** What an admin reads before they decide about someone's money. */
describe('AdminDisputesComponent', () => {
  let fixture: ComponentFixture<AdminDisputesComponent>;
  let backend: HttpTestingController;

  const buttons = () =>
    [...fixture.nativeElement.querySelectorAll('article button')].map((button: HTMLElement) =>
      button.textContent!.trim(),
    );
  const text = () => (fixture.nativeElement as HTMLElement).textContent!.replace(/\s+/g, ' ');

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    backend = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AdminDisputesComponent);
    await fixture.whenStable();
    backend
      .expectOne(({ url }) => url === '/api/admin/disputes')
      .flush({ content: [DISPUTE], totalPages: 1 });
    await fixture.whenStable();
  });

  async function openOrder(deliveredAt: string | null): Promise<void> {
    fixture.nativeElement.querySelector('article button').click();
    backend.expectOne('/api/admin/orders/o1').flush(orderThatWas(deliveredAt));
    await fixture.whenStable();
  }

  it('offers no decision before the admin has seen the order', () => {
    expect(buttons()).toEqual(['Look at the order and decide']);
  });

  it('pays the seller only for a delivered order', async () => {
    await openOrder('2026-01-01T12:00:00Z');

    expect(buttons()).toContain('Pay the seller');
    expect(text()).toContain('the seller gets €19.00');
  });

  it('sends the seller back to work when nothing was delivered', async () => {
    await openOrder(null);

    expect(buttons()).toContain('Let the seller deliver');
    expect(buttons()).not.toContain('Pay the seller');
    expect(text()).toContain('no money before they deliver');
  });
});
