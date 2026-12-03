package com.ecommerce.project.controller;

import com.ecommerce.project.config.AppConstants;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AuthenticationResult;
import com.ecommerce.project.payload.ChangePasswordRequest;
import com.ecommerce.project.payload.ForgotPasswordRequest;
import com.ecommerce.project.payload.ResetPasswordRequest;
import com.ecommerce.project.payload.VerifyOtpRequest;
import com.ecommerce.project.repositories.UserRepository;
import com.ecommerce.project.security.request.LoginRequest;
import com.ecommerce.project.security.request.SignupRequest;
import com.ecommerce.project.security.response.MessageResponse;
import com.ecommerce.project.service.AuthService;
import com.ecommerce.project.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequest loginRequest) {
        AuthenticationResult result = authService.login(loginRequest);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.getJwtCookie().toString())
                .body(result.getResponse());
    }

    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        return authService.register(signUpRequest);
    }

    @GetMapping("/username")
    public String currentUserName(Authentication authentication) {
        return authentication != null ? authentication.getName() : "";
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Unauthorized: Please log in first"));
        }

        User user = userRepository.findByUserName(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Current password is incorrect"));
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("New password must be different from current password"));
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("Password changed successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
            user.setResetOtp(otp);
            user.setResetOtpExpiry(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
            userRepository.save(user);

            emailService.sendOtpEmail(user.getEmail(), otp);
        }

        return ResponseEntity.ok(
                new MessageResponse("If an account exists with this email, a 6-digit OTP has been sent."));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String otp = request.getOtp().trim();

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect or expired"));
        }

        User user = userOpt.get();
        if (user.getResetOtp() == null || user.getResetOtpExpiry() == null) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect or not requested"));
        }

        if (LocalDateTime.now().isAfter(user.getResetOtpExpiry())) {
            clearResetOtp(user);
            userRepository.save(user);
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP has expired. Please request a new OTP"));
        }

        if (!user.getResetOtp().equals(otp)) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect"));
        }

        return ResponseEntity.ok(new MessageResponse("OTP verified successfully"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String otp = request.getOtp().trim();

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect or expired"));
        }

        User user = userOpt.get();
        if (user.getResetOtp() == null || user.getResetOtpExpiry() == null) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect or not requested"));
        }

        if (LocalDateTime.now().isAfter(user.getResetOtpExpiry())) {
            clearResetOtp(user);
            userRepository.save(user);
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP has expired. Please request a new OTP"));
        }

        if (!user.getResetOtp().equals(otp)) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("OTP was incorrect"));
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("New password must be different from current password"));
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        clearResetOtp(user);
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("Password reset successfully. You can now sign in."));
    }

    private void clearResetOtp(User user) {
        user.setResetOtp(null);
        user.setResetOtpExpiry(null);
    }

    @GetMapping("/user")
    public ResponseEntity<?> getUserDetails(Authentication authentication) {
        return ResponseEntity.ok().body(authService.getCurrentUserDetails(authentication));
    }

    @PostMapping("/signout")
    public ResponseEntity<?> signoutUser() {
        ResponseCookie cookie = authService.logoutUser();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new MessageResponse("You've been signed out!"));
    }

    @GetMapping("/sellers")
    public ResponseEntity<?> getAllSellers(
            @RequestParam(name = "pageNumber", defaultValue = AppConstants.PAGE_NUMBER, required = false) Integer pageNumber) {

        Sort sortByAndOrder = Sort.by(AppConstants.SORT_USERS_BY).descending();
        Pageable pageDetails = PageRequest.of(
                pageNumber,
                Integer.parseInt(AppConstants.PAGE_SIZE),
                sortByAndOrder);

        return ResponseEntity.ok(authService.getAllSellers(pageDetails));
    }
}
