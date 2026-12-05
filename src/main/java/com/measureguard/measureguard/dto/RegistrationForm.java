package com.measureguard.measureguard.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class RegistrationForm {

    // Shopkeeper details
    @NotBlank
    private String ownerName;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String phone;

    @NotBlank
    @Size(min = 6, message = "Password must contain at least 6 characters")
    private String password;

    // Shop details
    @NotBlank
    private String shopName;

    @NotBlank
    private String address;

    @NotBlank
    private String district;

    @NotBlank
    private String state;

    private Double latitude;

    private Double longitude;

    // Machine details
    @NotBlank
    private String serialNumber;

    @NotBlank
    private String manufacturer;

    @NotBlank
    private String machineType;

    private LocalDate purchaseDate;

    private String purchaseDetails;
}