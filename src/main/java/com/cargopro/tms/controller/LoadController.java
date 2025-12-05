package com.cargopro.tms.controller;

import com.cargopro.tms.dto.CreateLoadRequest;
import com.cargopro.tms.dto.LoadDTO;
import com.cargopro.tms.entity.Load;
import com.cargopro.tms.service.LoadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/load")
@RequiredArgsConstructor
public class LoadController {

    private final LoadService loadService;

    @PostMapping
    public ResponseEntity<LoadDTO> createLoad(@Valid @RequestBody CreateLoadRequest request) {
        LoadDTO load = loadService.createLoad(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(load);
    }

    @GetMapping
    public ResponseEntity<Page<LoadDTO>> getLoads(
            @RequestParam(required = false) String shipperId,
            @RequestParam(required = false) Load.LoadStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<LoadDTO> loads = loadService.getLoads(shipperId, status, pageable);
        return ResponseEntity.ok(loads);
    }

    @GetMapping("/{loadId}")
    public ResponseEntity<LoadDTO> getLoadById(@PathVariable UUID loadId) {
        LoadDTO load = loadService.getLoadById(loadId);
        return ResponseEntity.ok(load);
    }

    @PatchMapping("/{loadId}/cancel")
    public ResponseEntity<LoadDTO> cancelLoad(@PathVariable UUID loadId) {
        LoadDTO load = loadService.cancelLoad(loadId);
        return ResponseEntity.ok(load);
    }

    @GetMapping("/{loadId}/best-bids")
    public ResponseEntity<List<com.cargopro.tms.dto.BidDTO>> getBestBids(@PathVariable UUID loadId) {
        List<com.cargopro.tms.dto.BidDTO> bids = loadService.getBestBids(loadId);
        return ResponseEntity.ok(bids);
    }
}



