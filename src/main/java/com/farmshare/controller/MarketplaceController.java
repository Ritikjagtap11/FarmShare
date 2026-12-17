package com.farmshare.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import com.farmshare.entities.Equipment;

import com.farmshare.service.MarketplaceService;

@Controller
public class MarketplaceController {

	private final MarketplaceService marketplaceService;
	
	
	public MarketplaceController(MarketplaceService marketplaceService) {
		this.marketplaceService = marketplaceService;
	}
	
	@GetMapping("/equipment")
	public String showEquipment(Model model) {
		
		model.addAttribute("equipmentList",
				marketplaceService.getAvailableEquipment());
		
		return "marketplace/equipment-list";
	}
	
	@GetMapping("equipment/search")
	public String searchEquipment(
			@RequestParam String name,
			Model model) {
		model.addAttribute("equipmentList",
				marketplaceService.searchEquipment(name));
		
		return "marketplace/equipment-list";
	}
	
	@GetMapping("/equipment/category/{category}")
	public String filterByCategory(
			@PathVariable String category,
			Model model) {
		model.addAttribute("equipmentList",
				marketplaceService.getEquipmentByCategory(category));
		
		model.addAttribute("selectedCategory",category);
		
		return "marketplace/equipment-list";
	}
	
	@GetMapping("/equipment/{id}")
	public String showEquipmentDetails(
			@PathVariable Long id,
			Model model) {
		
		Equipment equipment = marketplaceService.getEquipmentById(id);
		
		model.addAttribute("equipment",equipment);//fetch obj access under equipment
		
		return "marketplace/equipment-details";
	}
	
	@GetMapping("/")  //routhing change by piyush 
	public String showHome(Model model) {
		
		model.addAttribute("equipmentList",
				marketplaceService.getAvailableEquipment());
		
		return "home";
	}
	
	@GetMapping("/marketplace")
	public String redirectMarketplace() {
		return "redirect:/";
	}
}





