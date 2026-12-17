package com.farmshare.controller;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.farmshare.dto.LoginRequest;
import com.farmshare.dto.RegisterRequest;
import com.farmshare.security.JwtService;
import com.farmshare.service.MarketplaceService;
import com.farmshare.service.UserService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@Controller
@RequiredArgsConstructor
public class AuthController {

	
	private final UserService userService;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	

//    AuthController(MarketplaceService marketplaceService) {
//        this.marketplaceService = marketplaceService;
//    }
	
//	@GetMapping("/")
//	public String showHomePage(Model model) {
//	   model.addAttribute("equipmentList", marketplaceService.getAvailableEquipment());   
//		return "home";
//	}
	
	/*
	 * - Method name: showRegisterPage
		- Mapping: /register
		- Return type: String
		- Return view: auth/register
	 */
	@GetMapping("/register")
	public String showRegisterPage(
	        @ModelAttribute("registerRequest") RegisterRequest request) {

	    return "auth/register";
	}
	
	/*
	 * Property	Requirement
		Mapping	POST /register
		Annotation	"@PostMapping(""/register"")"
		Method name	registerUser
		Return type	String
		Parameter	@ModelAttribute RegisterRequest request
		Service call	userService.registerUser(request)
		Return	redirect:/login
	 */
	@PostMapping("/register")
	public String registerUser(
	        @ModelAttribute("registerRequest") @Valid RegisterRequest request,
	        BindingResult result,
	        Model model) {

	    if (result.hasErrors()) {
	        return "auth/register";
	    }

	    try {
	        userService.registerUser(request);
	        return "redirect:/login?registered";

	    } catch (IllegalArgumentException ex) {
	        model.addAttribute("emailError", ex.getMessage());
	        return "auth/register";
	    }
	}
	
	/*
	 * - @GetMapping
		- URL: /login
		- @ModelAttribute("loginRequest")
		- Parameter type: LoginRequest
		- Return view: auth/login
	 */
	@GetMapping("/login")
	public String showLoginPage(@ModelAttribute("loginRequest") LoginRequest request) {
		return "auth/login";
	}
	

@PostMapping("/login")
public String login(
        @ModelAttribute("loginRequest") @Valid LoginRequest request,
        BindingResult result,
        HttpServletResponse response,
        Model model) {

    if (result.hasErrors()) {
        return "auth/login";
    }

    try {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        String token = jwtService.generateToken(request.getEmail());

        Cookie cookie = new Cookie("JWT_TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // true in production with HTTPS
        cookie.setPath("/");
        cookie.setMaxAge(60 * 60);

        response.addCookie(cookie);

        // Get logged-in user's role
        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        if (role.equals("ROLE_ADMIN")) {
            return "redirect:/admin/dashboard";
        }

        return "redirect:/user/dashboard";

    } catch (org.springframework.security.core.AuthenticationException e) {
        model.addAttribute("error", "Invalid email or password");
        return "auth/login";
    }
}

	
	@PostMapping("/logout")
	public String logout(HttpServletResponse response) {

	    Cookie cookie = new Cookie("JWT_TOKEN", null);
	    cookie.setHttpOnly(true);
	    cookie.setSecure(false);
	    cookie.setPath("/");
	    cookie.setMaxAge(0);

	    response.addCookie(cookie);

	    return "redirect:/login?logout";
	}
	
	@GetMapping("/admin/users")
	public String showAllUsers(Model model) {

	    model.addAttribute("users", userService.getAllUsers());

	    return "admin/users";
	}
	
//	@GetMapping("/admin/dashboard")
//	public String adminDashboard() {
//	    return "admin/dashboard";
//	}

	@GetMapping("/user/dashboard")
	public String userDashboard() {
	    return "user/dashboard";
	}
}
