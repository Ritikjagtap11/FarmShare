package com.farmshare.controller;

import java.security.Principal;
import java.util.Comparator;
import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.farmshare.dto.LoginRequest;
import com.farmshare.dto.RegisterRequest;
import com.farmshare.entities.Booking;
import com.farmshare.enums.BookingStatus;
import com.farmshare.security.JwtService;
import com.farmshare.service.BookingService;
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

    private final BookingService bookingService;


    // =====================================
    // SHOW REGISTRATION PAGE
    // =====================================

    @GetMapping("/register")
    public String showRegisterPage(
            @ModelAttribute("registerRequest")
            RegisterRequest request) {

        return "auth/register";
    }


    // =====================================
    // USER REGISTRATION
    // =====================================

    @PostMapping("/register")
    public String registerUser(
            @ModelAttribute("registerRequest")
            @Valid RegisterRequest request,
            BindingResult result,
            Model model) {

        if (result.hasErrors()) {

            return "auth/register";
        }

        try {

            userService.registerUser(request);

            return "redirect:/login?registered";

        } catch (IllegalArgumentException ex) {

            model.addAttribute(
                    "emailError",
                    ex.getMessage()
            );

            return "auth/register";
        }
    }


    // =====================================
    // SHOW LOGIN PAGE
    // =====================================

    @GetMapping("/login")
    public String showLoginPage(
            @ModelAttribute("loginRequest")
            LoginRequest request) {

        return "auth/login";
    }


    // =====================================
    // USER AND ADMIN LOGIN
    // =====================================

    @PostMapping("/login")
    public String login(
            @ModelAttribute("loginRequest")
            @Valid LoginRequest request,
            BindingResult result,
            HttpServletResponse response,
            Model model) {

        if (result.hasErrors()) {

            return "auth/login";
        }

        try {

            // Authenticate user

            var authentication =
                    authenticationManager.authenticate(

                            new UsernamePasswordAuthenticationToken(
                                    request.getEmail(),
                                    request.getPassword()
                            )
                    );


            // Generate JWT Token

            String token =
                    jwtService.generateToken(request.getEmail());


            // Store JWT Token in Cookie

            Cookie cookie = new Cookie("JWT_TOKEN", token);

            cookie.setHttpOnly(true);
            cookie.setSecure(false); // Local HTTP development
            cookie.setPath("/");
            cookie.setMaxAge(60 * 60);

            response.addCookie(cookie);


            // Get User Role

            String role = authentication.getAuthorities()
                    .iterator()
                    .next()
                    .getAuthority();


            // Admin Login

            if (role.equals("ROLE_ADMIN")) {

                return "redirect:/admin/dashboard";
            }


            // User Login

            return "redirect:/user/dashboard";


        } catch (AuthenticationException e) {

            model.addAttribute(
                    "error",
                    "Invalid email or password"
            );

            return "auth/login";
        }
    }


    // =====================================
    // LOGOUT
    // =====================================

    @PostMapping("/logout")
    public String logout(HttpServletResponse response) {

        Cookie cookie = new Cookie("JWT_TOKEN", "");

        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge(0);

        response.addCookie(cookie);

        return "redirect:/login?logout";
    }


    // =====================================
    // ADMIN - VIEW ALL USERS
    // =====================================

    @GetMapping("/admin/users")
    public String showAllUsers(Model model) {

        model.addAttribute(
                "users",
                userService.getAllUsers()
        );

        return "admin/users";
    }


    // =====================================
    // USER DASHBOARD
    // =====================================

    @GetMapping("/user/dashboard")
    public String userDashboard(
            Principal principal,
            Model model) {

        // Get Logged-in User Email

        String email = principal.getName();


        // Get All Bookings of Logged-in User

        List<Booking> bookings =
                bookingService.getUserBookings(email);


        // Total Bookings

        long totalBookings = bookings.size();


        // Pending Bookings

        long pendingBookings = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.PENDING)

                .count();


        // Accepted Bookings

        long acceptedBookings = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.ACCEPTED)

                .count();


        // Active Rentals

        long activeRentals = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.ACTIVE)

                .count();


        // Completed Rentals

        long completedRentals = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.COMPLETED)

                .count();


        // Cancelled Bookings

        long cancelledBookings = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.CANCELLED)

                .count();


        // Rejected Bookings

        long rejectedBookings = bookings.stream()

                .filter(b -> b.getBookingStatus()
                        == BookingStatus.REJECTED)

                .count();


        // Latest 5 Bookings

        List<Booking> recentBookings = bookings.stream()

                .sorted(
                        Comparator.comparing(Booking::getId)
                                .reversed()
                )

                .limit(5)

                .toList();


        // Send Data to Thymeleaf

        model.addAttribute("email", email);

        model.addAttribute(
                "totalBookings",
                totalBookings
        );

        model.addAttribute(
                "pendingBookings",
                pendingBookings
        );

        model.addAttribute(
                "acceptedBookings",
                acceptedBookings
        );

        model.addAttribute(
                "activeRentals",
                activeRentals
        );

        model.addAttribute(
                "completedRentals",
                completedRentals
        );

        model.addAttribute(
                "cancelledBookings",
                cancelledBookings
        );

        model.addAttribute(
                "rejectedBookings",
                rejectedBookings
        );

        model.addAttribute(
                "recentBookings",
                recentBookings
        );


        return "user/dashboard";
    }

}

//package com.farmshare.controller;
//
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
//import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
//import org.springframework.validation.BindingResult;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.ModelAttribute;
//import org.springframework.web.bind.annotation.PostMapping;
//
//import com.farmshare.dto.LoginRequest;
//import com.farmshare.dto.RegisterRequest;
//import com.farmshare.security.JwtService;
//import com.farmshare.service.MarketplaceService;
//import com.farmshare.service.UserService;
//
//import jakarta.servlet.http.Cookie;
//import jakarta.servlet.http.HttpServletResponse;
//import jakarta.validation.Valid;
//import lombok.RequiredArgsConstructor;
//
//
//@Controller
//@RequiredArgsConstructor
//public class AuthController {
//
//	
//	private final UserService userService;
//	private final AuthenticationManager authenticationManager;
//	private final JwtService jwtService;
//	
//
////    AuthController(MarketplaceService marketplaceService) {
////        this.marketplaceService = marketplaceService;
////    }
//	
////	@GetMapping("/")
////	public String showHomePage(Model model) {
////	   model.addAttribute("equipmentList", marketplaceService.getAvailableEquipment());   
////		return "home";
////	}
//	
//	/*
//	 * - Method name: showRegisterPage
//		- Mapping: /register
//		- Return type: String
//		- Return view: auth/register
//	 */
//	@GetMapping("/register")
//	public String showRegisterPage(
//	        @ModelAttribute("registerRequest") RegisterRequest request) {
//
//	    return "auth/register";
//	}
//	
//	/*
//	 * Property	Requirement
//		Mapping	POST /register
//		Annotation	"@PostMapping(""/register"")"
//		Method name	registerUser
//		Return type	String
//		Parameter	@ModelAttribute RegisterRequest request
//		Service call	userService.registerUser(request)
//		Return	redirect:/login
//	 */
//	@PostMapping("/register")
//	public String registerUser(
//	        @ModelAttribute("registerRequest") @Valid RegisterRequest request,
//	        BindingResult result,
//	        Model model) {
//
//	    if (result.hasErrors()) {
//	        return "auth/register";
//	    }
//
//	    try {
//	        userService.registerUser(request);
//	        return "redirect:/login?registered";
//
//	    } catch (IllegalArgumentException ex) {
//	        model.addAttribute("emailError", ex.getMessage());
//	        return "auth/register";
//	    }
//	}
//	
//	/*
//	 * - @GetMapping
//		- URL: /login
//		- @ModelAttribute("loginRequest")
//		- Parameter type: LoginRequest
//		- Return view: auth/login
//	 */
//	@GetMapping("/login")
//	public String showLoginPage(@ModelAttribute("loginRequest") LoginRequest request) {
//		return "auth/login";
//	}
//	
//
//@PostMapping("/login")
//public String login(
//        @ModelAttribute("loginRequest") @Valid LoginRequest request,
//        BindingResult result,
//        HttpServletResponse response,
//        Model model) {
//
//    if (result.hasErrors()) {
//        return "auth/login";
//    }
//
//    try {
//        var authentication = authenticationManager.authenticate(
//                new UsernamePasswordAuthenticationToken(
//                        request.getEmail(),
//                        request.getPassword()
//                )
//        );
//
//        String token = jwtService.generateToken(request.getEmail());
//
//        Cookie cookie = new Cookie("JWT_TOKEN", token);
//        cookie.setHttpOnly(true);
//        cookie.setSecure(false); // true in production with HTTPS
//        cookie.setPath("/");
//        cookie.setMaxAge(60 * 60);
//
//        response.addCookie(cookie);
//
//        // Get logged-in user's role
//        String role = authentication.getAuthorities()
//                .iterator()
//                .next()
//                .getAuthority();
//
//        if (role.equals("ROLE_ADMIN")) {
//            return "redirect:/admin/dashboard";
//        }
//
//        return "redirect:/user/dashboard";
//
//    } catch (org.springframework.security.core.AuthenticationException e) {
//        model.addAttribute("error", "Invalid email or password");
//        return "auth/login";
//    }
//}
//
//	
//	@PostMapping("/logout")
//	public String logout(HttpServletResponse response) {
//
//	    Cookie cookie = new Cookie("JWT_TOKEN", null);
//	    cookie.setHttpOnly(true);
//	    cookie.setSecure(false);
//	    cookie.setPath("/");
//	    cookie.setMaxAge(0);
//
//	    response.addCookie(cookie);
//
//	    return "redirect:/login?logout";
//	}
//	
//	@GetMapping("/admin/users")
//	public String showAllUsers(Model model) {
//
//	    model.addAttribute("users", userService.getAllUsers());
//
//	    return "admin/users";
//	}
//	
////	@GetMapping("/admin/dashboard")
////	public String adminDashboard() {
////	    return "admin/dashboard";
////	}
//
//	@GetMapping("/user/dashboard")
//	public String userDashboard() {
//	    return "user/dashboard";
//	}
//}
