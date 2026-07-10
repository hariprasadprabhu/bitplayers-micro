package com.auction.auth.service;

import com.auction.auth.dto.response.AuthResponse;
import com.auction.auth.entity.EmailVerificationToken;
import com.auction.auth.entity.User;
import com.auction.auth.exception.ResourceNotFoundException;
import com.auction.auth.repository.EmailVerificationTokenRepository;
import com.auction.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Value("${resend.api-key:}")
    private String resendApiKey;

    @Value("${resend.from:noreply@bidplayers.in}")
    private String fromEmail;

    @Value("${app.name:AuctionDeck}")
    private String appName;

    @Transactional
    public void sendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

        // Delete existing tokens
        tokenRepository.deleteByEmail(email);

        String otp = String.format("%06d", new Random().nextInt(1_000_000));
        EmailVerificationToken token = EmailVerificationToken.builder()
                .email(email).otp(otp)
                .expiresAt(LocalDateTime.now().plusMinutes(15))
                .used(false)
                .build();
        tokenRepository.save(token);

        sendEmailViaResend(email, user.getName(), otp);
    }

    @Transactional
    public AuthResponse verifyOtp(String email, String otp) {
        EmailVerificationToken token = tokenRepository.findTopByEmailOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new IllegalArgumentException("No OTP found for email: " + email));

        if (token.isUsed()) throw new IllegalArgumentException("OTP already used.");
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) throw new IllegalArgumentException("OTP expired.");
        if (!token.getOtp().equals(otp)) throw new IllegalArgumentException("Invalid OTP.");

        token.setUsed(true);
        tokenRepository.save(token);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        user.setEmailVerified(true);
        userRepository.save(user);

        return authService.generateAuthResponse(user);
    }

    @Transactional
    public void sendPasswordResetOtp(String email) {
        userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        sendOtp(email);
    }

    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        EmailVerificationToken token = tokenRepository.findTopByEmailOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new IllegalArgumentException("No OTP found."));
        if (token.isUsed() || token.getExpiresAt().isBefore(LocalDateTime.now()) || !token.getOtp().equals(otp)) {
            throw new IllegalArgumentException("Invalid or expired OTP.");
        }
        token.setUsed(true);
        tokenRepository.save(token);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        user.setPassword(org.springframework.security.crypto.bcrypt.BCrypt.hashpw(newPassword,
                org.springframework.security.crypto.bcrypt.BCrypt.gensalt()));
        userRepository.save(user);
    }

    private void sendEmailViaResend(String toEmail, String name, String otp) {
        if (resendApiKey == null || resendApiKey.isBlank()) {
            log.warn("Resend API key not configured – skipping email send. OTP for {}: {}", toEmail, otp);
            return;
        }
        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(resendApiKey);

            String html = "<h2>Your " + appName + " OTP</h2><p>Hi " + name + ",</p>"
                    + "<p>Your verification code is: <strong>" + otp + "</strong></p>"
                    + "<p>This code expires in 15 minutes.</p>";

            Map<String, Object> body = Map.of(
                "from", fromEmail,
                "to", new String[]{toEmail},
                "subject", appName + " – Email Verification OTP",
                "html", html
            );

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            restTemplate.postForEntity("https://api.resend.com/emails", entity, Map.class);
            log.info("OTP sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage());
        }
    }
}

