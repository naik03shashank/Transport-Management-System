package com.cargopro.tms.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateTransporterRequest {
    @NotBlank(message = "Company name is required")
    private String companyName;

    @DecimalMin(value = "0.0", message = "Rating must be at least 0.0")
    @DecimalMax(value = "5.0", message = "Rating must be at most 5.0")
    private Double rating = 0.0;

    @NotNull(message = "Available trucks map is required")
    @NotEmpty(message = "At least one truck type must be specified")
    private Map<String, @Min(0) Integer> availableTrucks;
}


