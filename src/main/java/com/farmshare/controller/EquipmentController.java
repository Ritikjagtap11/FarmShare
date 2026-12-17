package com.farmshare.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.farmshare.dto.EquipmentRequestDTO;
import com.farmshare.dto.EquipmentResponseDTO;
import com.farmshare.exception.EquipmentNotFoundException;
import com.farmshare.service.EquipmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/equipment")
@RequiredArgsConstructor
public class EquipmentController {

    // Constructor Based Dependency Injection
    private final EquipmentService equipmentService;
   

    // 1. Display All Equipment
    @GetMapping
    public String getAllEquipment(Model map) {

        map.addAttribute("equipmentList",
                equipmentService.getAllEquipment());

        return "equipment/manage-equipment";
    }

    // 2. Display Add Equipment Form
    @GetMapping("/add")
    public String showAddEquipmentForm(Model map) {

        map.addAttribute("equipment",
                new EquipmentRequestDTO());

        return "equipment/add-equipment";
    }

    // 3. Save New Equipment
    @PostMapping("/save")
    public String saveEquipment(
            @Valid @ModelAttribute("equipment")
            EquipmentRequestDTO equipmentDTO,
            BindingResult result,
            RedirectAttributes flashMap) {

        // Check validation errors
        if (result.hasErrors()) {

            return "equipment/add-equipment";
        }

        // Call Service Layer
        equipmentService.addEquipment(equipmentDTO);

        // Success Message
        flashMap.addFlashAttribute("success",
                "Equipment added successfully");

        return "redirect:/admin/equipment";
    }

    // 4. Display Edit Equipment Form
    @GetMapping("/edit/{id}")
    public String showEditEquipmentForm(
            @PathVariable() Long id,
            Model map) {

        // Get existing equipment details
        EquipmentResponseDTO responseDTO =
                equipmentService.getEquipmentById(id);

        // Convert ResponseDTO to RequestDTO
        EquipmentRequestDTO requestDTO =
                new EquipmentRequestDTO();

        requestDTO.setName(responseDTO.getName());
        requestDTO.setCategory(responseDTO.getCategory());
        requestDTO.setDescription(responseDTO.getDescription());
        requestDTO.setPricePerDay(responseDTO.getPricePerDay());
        requestDTO.setLocation(responseDTO.getLocation());
        requestDTO.setImageUrl(responseDTO.getImageUrl());
        requestDTO.setAvailable(responseDTO.getAvailable());

        // Send data to Thymeleaf View
        map.addAttribute("equipment", requestDTO);

        map.addAttribute("equipmentId", id);

        return "equipment/edit-equipment";
    }

    // 5. Update Equipment
    @PostMapping("/update/{id}")
    public String updateEquipment(
            @PathVariable() Long id,
            @Valid @ModelAttribute("equipment")
            EquipmentRequestDTO equipmentDTO,
            BindingResult result,
            Model map,
            RedirectAttributes flashMap) {

        // Check validation errors
    	if (result.hasErrors()) {

    	    map.addAttribute("equipmentId", id);

    	    EquipmentResponseDTO existingEquipment =
    	            equipmentService.getEquipmentById(id);

    	    equipmentDTO.setImageUrl(existingEquipment.getImageUrl());

    	    return "equipment/edit-equipment";
    	}

        // Call Service Layer
        equipmentService.updateEquipment(id, equipmentDTO);

        // Success Message
        flashMap.addFlashAttribute("success",
                "Equipment updated successfully");

        return "redirect:/admin/equipment";
    }

    // 6. Delete Equipment
    @PostMapping("/delete/{id}")
    public String deleteEquipment(
            @PathVariable() Long id,
            RedirectAttributes flashMap) {

        try {

            String message =
                    equipmentService.deleteEquipment(id);

            flashMap.addFlashAttribute("success", message);

        } catch (IllegalStateException e) {

            // Equipment has booking history
            flashMap.addFlashAttribute("error",
                    e.getMessage());
        }

        return "redirect:/admin/equipment";
    }

    // 7. Custom Exception Handling
    @ExceptionHandler(EquipmentNotFoundException.class)
    public String handleEquipmentNotFoundException(
            EquipmentNotFoundException e,
            RedirectAttributes flashMap) {

        // Add Error Message
        flashMap.addFlashAttribute("error",
                e.getMessage());

        return "redirect:/admin/equipment";
    }
}