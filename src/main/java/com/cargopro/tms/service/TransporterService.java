package com.cargopro.tms.service;

import com.cargopro.tms.dto.CreateTransporterRequest;
import com.cargopro.tms.dto.TransporterDTO;
import com.cargopro.tms.dto.UpdateTrucksRequest;
import com.cargopro.tms.entity.Transporter;
import com.cargopro.tms.exception.ResourceNotFoundException;
import com.cargopro.tms.repository.TransporterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransporterService {

    private final TransporterRepository transporterRepository;

    @Transactional
    public TransporterDTO createTransporter(CreateTransporterRequest request) {
        if (transporterRepository.findByCompanyName(request.getCompanyName()).isPresent()) {
            throw new IllegalArgumentException("Transporter with company name already exists: " + request.getCompanyName());
        }

        Transporter transporter = new Transporter();
        transporter.setCompanyName(request.getCompanyName());
        transporter.setRating(request.getRating() != null ? request.getRating() : 0.0);
        transporter.setAvailableTrucks(request.getAvailableTrucks());

        Transporter saved = transporterRepository.save(transporter);
        return convertToDTO(saved);
    }

    public TransporterDTO getTransporterById(UUID transporterId) {
        Transporter transporter = transporterRepository.findById(transporterId)
                .orElseThrow(() -> new ResourceNotFoundException("Transporter not found with id: " + transporterId));
        return convertToDTO(transporter);
    }

    @Transactional
    public TransporterDTO updateTrucks(UUID transporterId, UpdateTrucksRequest request) {
        Transporter transporter = transporterRepository.findById(transporterId)
                .orElseThrow(() -> new ResourceNotFoundException("Transporter not found with id: " + transporterId));

        transporter.setAvailableTrucks(request.getAvailableTrucks());
        Transporter saved = transporterRepository.save(transporter);
        return convertToDTO(saved);
    }

    private TransporterDTO convertToDTO(Transporter transporter) {
        TransporterDTO dto = new TransporterDTO();
        dto.setTransporterId(transporter.getTransporterId());
        dto.setCompanyName(transporter.getCompanyName());
        dto.setRating(transporter.getRating());
        dto.setAvailableTrucks(transporter.getAvailableTrucks());
        return dto;
    }
}



