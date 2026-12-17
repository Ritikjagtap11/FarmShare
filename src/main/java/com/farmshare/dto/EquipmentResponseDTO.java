package com.farmshare.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class EquipmentResponseDTO {

    private Long id;

    private String name;

    private String category;

    private String description;

    private BigDecimal pricePerDay;

    private String location;

    private Boolean available;
    
    private String imageUrl;

}