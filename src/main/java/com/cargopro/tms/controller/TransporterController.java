package com.cargopro.tms.controller;

import com.cargopro.tms.dto.CreateTransporterRequest;
import com.cargopro.tms.dto.TransporterDTO;
import com.cargopro.tms.dto.UpdateTrucksRequest;
import com.cargopro.tms.service.TransporterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/transporter")
@RequiredArgsConstructor
public class TransporterController {

    private final TransporterService transporterService;

    @PostMapping
    public ResponseEntity<TransporterDTO> createTransporter(@Valid @RequestBody CreateTransporterRequest request) {
        TransporterDTO transporter = transporterService.createTransporter(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(transporter);
    }

    @GetMapping("/{transporterId}")
    public ResponseEntity<TransporterDTO> getTransporterById(@PathVariable UUID transporterId) {
        TransporterDTO transporter = transporterService.getTransporterById(transporterId);
        return ResponseEntity.ok(transporter);
    }

    @PutMapping("/{transporterId}/trucks")
    public ResponseEntity<TransporterDTO> updateTrucks(
            @PathVariable UUID transporterId,
            @Valid @RequestBody UpdateTrucksRequest request) {
        TransporterDTO transporter = transporterService.updateTrucks(transporterId, request);
        return ResponseEntity.ok(transporter);
    }
}



