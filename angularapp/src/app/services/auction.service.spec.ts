import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { CurrentAuction } from '../../models/auction.model';
import { AuctionService } from './auction.service';

describe('AuctionService.watch', () => {
  let service: AuctionService;
  const fetchMock = vi.fn();

  beforeEach(() => {
    vi.useFakeTimers();
    vi.stubGlobal('fetch', fetchMock);
    fetchMock.mockReset();
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
    service = TestBed.inject(AuctionService);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  /** A response that sends these chunks and then drops the connection. */
  function streamOf(...chunks: string[]): Response {
    return new Response(
      new ReadableStream({
        start(controller) {
          chunks.forEach((chunk) => controller.enqueue(new TextEncoder().encode(chunk)));
          controller.close();
        },
      }),
    );
  }

  it('reads updates even when they arrive in pieces, and ignores pings', async () => {
    fetchMock.mockResolvedValueOnce(
      streamOf(
        ':ping\n\nevent:auction\nda',
        'ta:{"auction":null,"serverTime":"1"}\n',
        '\nevent:auction\ndata:{"auction":null,"serverTime":"2"}\n\n',
      ),
    );
    fetchMock.mockReturnValue(new Promise(() => undefined));
    const updates: (CurrentAuction | null)[] = [];

    const subscription = service.watch().subscribe((update) => updates.push(update));
    await vi.advanceTimersByTimeAsync(0);

    expect(updates.map((update) => update?.serverTime)).toEqual(['1', '2', undefined]);
    subscription.unsubscribe();
  });

  it('reconnects after the connection drops, until unsubscribed', async () => {
    fetchMock.mockRejectedValue(new TypeError('network down'));

    const subscription = service.watch().subscribe();
    await vi.advanceTimersByTimeAsync(0);
    expect(fetchMock).toHaveBeenCalledTimes(1);

    await vi.advanceTimersByTimeAsync(2000);
    expect(fetchMock).toHaveBeenCalledTimes(2);

    subscription.unsubscribe();
    await vi.advanceTimersByTimeAsync(10_000);
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it('asks for a new login when the token is rejected', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fetchMock.mockResolvedValue(new Response(null, { status: 401 }));

    const subscription = service.watch().subscribe();
    await vi.advanceTimersByTimeAsync(0);
    subscription.unsubscribe();

    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});
