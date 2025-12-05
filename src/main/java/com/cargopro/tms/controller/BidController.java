package com.cargopro.tms.controller;

import com.cargopro.tms.dto.BidDTO;
import com.cargopro.tms.dto.CreateBidRequest;
import com.cargopro.tms.entity.Bid;
import com.cargopro.tms.service.BidService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/bid")
@RequiredArgsConstructor
public class BidController {

    private final BidService bidService;

    @PostMapping
    public ResponseEntity<BidDTO> createBid(@Valid @RequestBody CreateBidRequest request) {
        BidDTO bid = bidService.createBid(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(bid);
    }

    @GetMapping
    public ResponseEntity<Page<BidDTO>> getBids(
            @RequestParam(required = false) UUID loadId,
            @RequestParam(required = false) UUID transporterId,
            @RequestParam(required = false) Bid.BidStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<BidDTO> bids = bidService.getBids(loadId, transporterId, status, pageable);
        return ResponseEntity.ok(bids);
    }

    @GetMapping("/{bidId}")
    public ResponseEntity<BidDTO> getBidById(@PathVariable UUID bidId) {
        BidDTO bid = bidService.getBidById(bidId);
        return ResponseEntity.ok(bid);
    }

    @PatchMapping("/{bidId}/reject")
    public ResponseEntity<BidDTO> rejectBid(@PathVariable UUID bidId) {
        BidDTO bid = bidService.rejectBid(bidId);
        return ResponseEntity.ok(bid);
    }
}



