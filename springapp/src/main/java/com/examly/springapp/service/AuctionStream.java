package com.examly.springapp.service;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.examly.springapp.dto.CurrentAuctionResponse;

import jakarta.annotation.PreDestroy;

/** Pushes the current auction to every connected browser whenever it changes. */
@Component
public class AuctionStream {

    private static final Logger log = LoggerFactory.getLogger(AuctionStream.class);

    /** Browsers reconnect after this, which also re-checks that they are still logged in. */
    private static final Duration MAX_CONNECTION = Duration.ofMinutes(30);

    private final AuctionService auctionService;
    private final Set<SseEmitter> connections = ConcurrentHashMap.newKeySet();

    /**
     * One thread does all the sending, and reads the state when it sends rather than when the change happened.
     * That way updates cannot arrive out of order, and a slow browser never holds up someone's bid.
     */
    private final ExecutorService sender = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "auction-stream");
        thread.setDaemon(true);
        return thread;
    });

    public AuctionStream(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    public SseEmitter connect() {
        SseEmitter connection = new SseEmitter(MAX_CONNECTION.toMillis());
        connection.onCompletion(() -> connections.remove(connection));
        connection.onTimeout(connection::complete);
        connection.onError(error -> connections.remove(connection));
        connections.add(connection);
        submit(() -> send(connection, message(auctionService.getCurrent())));
        return connection;
    }

    @TransactionalEventListener
    void onAuctionChanged(AuctionChangedEvent event) {
        submit(() -> {
            if (connections.isEmpty()) {
                return;
            }
            CurrentAuctionResponse current = auctionService.getCurrent();
            connections.forEach(connection -> send(connection, message(current)));
        });
    }

    /** Keeps proxies from dropping quiet connections, and finds browsers that have gone away. */
    @Scheduled(fixedRate = 15_000)
    void sendHeartbeat() {
        submit(() -> connections.forEach(connection -> send(connection, SseEmitter.event().comment("ping"))));
    }

    @PreDestroy
    void shutDown() {
        sender.shutdownNow();
        connections.forEach(SseEmitter::complete);
    }

    private static SseEmitter.SseEventBuilder message(CurrentAuctionResponse current) {
        return SseEmitter.event().name("auction").data(current);
    }

    private void send(SseEmitter connection, SseEmitter.SseEventBuilder message) {
        try {
            connection.send(message);
        } catch (IOException | IllegalStateException e) {
            connections.remove(connection);
        }
    }

    private void submit(Runnable task) {
        sender.execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                log.error("Could not send an auction update", e);
            }
        });
    }
}
