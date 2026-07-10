package com.auction.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank private String name;
    @Email @NotBlank private String email;
    @NotBlank private String password;
    private String phoneCountryCode;
    private String phoneNumber;
    private String organisation;
    private String sport;
    private Integer numberOfTeams;
}

