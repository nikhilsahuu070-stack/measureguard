package com.measureguard.measureguard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class MachineRegistrationDto {

    @NotNull(message = "Please select a shop")
    private Long shopId;

    @NotBlank(message = "Instrument type is required")
    private String machineType;

    @NotBlank(message = "Manufacturer is required")
    private String manufacturer;

    @NotBlank(message = "Model is required")
    private String model;

    @NotBlank(message = "Serial number is required")
    private String serialNumber;

    @NotBlank(message = "Capacity is required (e.g. 30 kg)")
    private String capacity;

    @NotBlank(message = "Accuracy / division is required (e.g. 5 g)")
    private String accuracyDivision;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate purchaseDate;

    private String purchaseDetails;

    private Double latitude;

    private Double longitude;
}