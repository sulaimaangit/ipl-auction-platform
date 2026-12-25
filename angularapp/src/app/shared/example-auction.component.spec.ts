import { TestBed } from '@angular/core/testing';

import { ExampleAuctionComponent } from './example-auction.component';

describe('ExampleAuctionComponent', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it('plays until the player is sold, and stops when paused', () => {
    const fixture = TestBed.createComponent(ExampleAuctionComponent);
    const page = fixture.nativeElement as HTMLElement;
    const later = (ms: number) => {
      vi.advanceTimersByTime(ms);
      fixture.detectChanges();
    };
    fixture.detectChanges();
    expect(page.querySelectorAll('li')).toHaveLength(0);

    later(1300 * 2);
    expect(page.querySelector('li')!.textContent).toContain('Hill Rangers');

    page.querySelector('button')!.click();
    fixture.detectChanges();
    later(1300 * 5);
    expect(page.querySelectorAll('li')).toHaveLength(2);

    page.querySelector('button')!.click();
    fixture.detectChanges();
    later(1300 * 3);
    expect(page.querySelector('.stamp')!.textContent).toBe('Sold');

    fixture.destroy();
    expect(vi.getTimerCount()).toBe(0);
  });
});
