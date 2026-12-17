package com.farmshare.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;

import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class EquipmentRequestDTO {

    @NotBlank(message = "Equipment name is required")
    @Size(min = 2, max = 100,
          message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Category is required")
    @Size(max = 50,
          message = "Category cannot exceed 50 characters")
    private String category;

    @Size(max = 1000,
          message = "Description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Price is required")
    @Min(value = 1,
         message = "Price must be at least 1")
    @Digits(integer = 8, fraction = 2,
            message = "Invalid price format")
    private BigDecimal pricePerDay;

    @NotBlank(message = "Location is required")
    @Size(max = 100,
          message = "Location cannot exceed 100 characters")
    private String location;

    @NotNull(message = "Availability is required")
    private Boolean available = true;

    private MultipartFile image;
    private String imageUrl;
}