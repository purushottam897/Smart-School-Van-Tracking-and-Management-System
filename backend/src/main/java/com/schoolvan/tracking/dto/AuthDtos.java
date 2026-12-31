package com.schoolvan.tracking.dto;

import com.schoolvan.tracking.entity.Enums.Role;
import com.schoolvan.tracking.entity.Enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Email or mobile number is required") String identifier,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record UserSummary(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            Role role,
            UserStatus status,
            Instant lastLoginAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInMs,
            UserSummary user
    ) {}

    public record ParentRegisterRequest(
            @NotBlank(message = "Student ID is required") String studentCode,
            @NotBlank(message = "Parent name is required") @Size(max = 150) String parentName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^\\+?[0-9\\s\\-]{8,18}$", message = "Enter a valid mobile number") String mobileNumber,
            @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String password,
            @NotBlank(message = "Confirm password is required") String confirmPassword
    ) {}

    public record VerifyOtpRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be 6 digits") String otp,
            @NotBlank String purpose
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be 6 digits") String otp,
            @NotBlank @Size(min = 8, max = 72) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Pattern(regexp = "^\\+?[0-9\\s\\-]{8,18}$", message = "Enter a valid mobile number") String mobileNumber,
            @Size(max = 500) String address
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record MessageResponse(String message) {}
}
