package com.examly.springapp.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.examly.springapp.dto.AuctionHistoryResponse;
import com.examly.springapp.dto.AuctionResponse;
import com.examly.springapp.dto.BidRequest;
import com.examly.springapp.dto.CurrentAuctionResponse;
import com.examly.springapp.dto.SquadChangesResponse;
import com.examly.springapp.dto.StartAuctionRequest;
import com.examly.springapp.service.AuctionService;
import com.examly.springapp.service.AuctionStream;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auction")
public class AuctionController {

    private final AuctionService auctionService;
    private final AuctionStream auctionStream;

    public AuctionController(AuctionService auctionService, AuctionStream auctionStream) {
        this.auctionService = auctionService;
        this.auctionStream = auctionStream;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse start(@Valid @RequestBody StartAuctionRequest request) {
        return auctionService.start(request.playerId());
    }

    @PostMapping("/{auctionId}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse placeBid(@PathVariable Long auctionId, @Valid @RequestBody BidRequest request,
            Principal principal) {
        return auctionService.placeBid(auctionId, principal.getName(), request.amount());
    }

    @PostMapping("/{auctionId}/close")
    public AuctionResponse close(@PathVariable Long auctionId) {
        return auctionService.close(auctionId);
    }

    @PostMapping("/{auctionId}/cancel")
    public AuctionResponse cancel(@PathVariable Long auctionId) {
        return auctionService.cancel(auctionId);
    }

    @GetMapping("/current")
    public CurrentAuctionResponse getCurrent() {
        return auctionService.getCurrent();
    }

    /** The current auction, followed by an update every time it changes. */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return auctionStream.connect();
    }

    @GetMapping("/history")
    public AuctionHistoryResponse getHistory(@RequestParam(defaultValue = "0") int page) {
        return auctionService.getHistory(page);
    }

    @GetMapping("/squad-changes")
    public SquadChangesResponse getSquadChanges(@RequestParam(defaultValue = "0") int page) {
        return auctionService.getSquadChanges(page);
    }

    @GetMapping("/{auctionId}")
    public AuctionResponse getById(@PathVariable Long auctionId) {
        return auctionService.getById(auctionId);
    }
}
