package com.cargopro.tms.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTrucksRequest {
    @NotNull(message = "Available trucks map is required")
    @NotEmpty(message = "At least one truck type must be specified")
    private Map<String, @Min(0) Integer> availableTrucks;
}


