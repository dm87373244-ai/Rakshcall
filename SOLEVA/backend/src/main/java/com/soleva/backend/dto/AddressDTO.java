package com.soleva.backend.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class AddressDTO {

    @Data
    public static class Request {
        @NotBlank private String fullName;
        @NotBlank @Size(max = 15) private String phone;
        @NotBlank private String addressLine1;
        private String addressLine2;
        @NotBlank private String city;
        @NotBlank private String state;
        @NotBlank @Size(min = 6, max = 6) private String pinCode;
        @Builder.Default private String country = "India";
        private String addressType;
        private Boolean isDefault = false;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String fullName;
        private String phone;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String pinCode;
        private String country;
        private String addressType;
        private Boolean isDefault;
        private LocalDateTime createdAt;
    }
}
