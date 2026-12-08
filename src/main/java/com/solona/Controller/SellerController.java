package com.solona.Controller;

import com.solona.domain.AccountStatus;
import com.solona.exception.SellerException;
import com.solona.modal.Seller;
import com.solona.modal.SellerReport;
import com.solona.modal.VerificationCode;
import com.solona.repository.VerificationCodeRepository;
import com.solona.request.LoginRequest;
import com.solona.response.AuthResponse;
import com.solona.service.AuthService;
import com.solona.service.EmailService;
import com.solona.service.SellerReportService;
import com.solona.service.SellerService;
import com.solona.utils.OtpUtil;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sellers")
public class SellerController {

    private final SellerService sellerService;
    private final VerificationCodeRepository verificationCodeRepository;
    private final AuthService authService;
    private final EmailService emailService;
    private final SellerReportService sellerReportService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginSeller(
            @RequestBody LoginRequest req
    ) throws Exception {
        String email = req.getEmail() != null ? req.getEmail().trim() : "";
        if (!email.startsWith("seller_")) {
            req.setEmail("seller_" + email);
        }
        AuthResponse authResponse = authService.signing(req);
        return ResponseEntity.ok(authResponse);
    }

    @PatchMapping("/verify/{otp}")
    public ResponseEntity<Seller> verifySellerEmail(@PathVariable String otp) throws Exception {
        if (otp == null || otp.isBlank()) {
            throw new IllegalArgumentException("Verification OTP is required");
        }

        VerificationCode verificationCode =
                verificationCodeRepository.findTopByOtpOrderByIdDesc(otp.trim());
        if (verificationCode == null || !otp.trim().equals(verificationCode.getOtp())) {
            throw new IllegalArgumentException("Invalid or expired verification OTP");
        }

        Seller verifiedSeller = sellerService.verifyEmail(
                verificationCode.getEmail(),
                verificationCode.getOtp()
        );
        verificationCodeRepository.delete(verificationCode);

        return new ResponseEntity<>(verifiedSeller, HttpStatus.OK);
    }

    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<Seller> createSeller(@RequestBody Seller seller) throws Exception, MessagingException {
        Seller savedSeller = sellerService.createSeller(seller);

        List<VerificationCode> existingCodes =
                verificationCodeRepository.findAllByEmail(savedSeller.getEmail());
        if (!existingCodes.isEmpty()) {
            verificationCodeRepository.deleteAll(existingCodes);
        }

        String otp = OtpUtil.generateOtp();
        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setOtp(otp);
        verificationCode.setEmail(savedSeller.getEmail());
        verificationCodeRepository.save(verificationCode);

        String frontendVerifyUrl = "http://localhost:3000/verify-seller/" + otp;
        String subject = "Solona Ecommerce Email Verification Code";
        String body = "Welcome to Solona Ecommerce!\n\n"
                + "Your verification OTP is: " + otp + "\n"
                + "Or verify your account directly using this link:\n"
                + frontendVerifyUrl;

        emailService.sendVerificationOtpEmail(savedSeller.getEmail(), otp, subject, body);
        return new ResponseEntity<>(savedSeller, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Seller> getSellerById(@PathVariable Long id) throws SellerException {
        Seller seller = sellerService.getSellerById(id);
        return new ResponseEntity<>(seller, HttpStatus.OK);
    }

    @GetMapping("/profile")
    public ResponseEntity<Seller> getSellerProfile(
            @RequestHeader("X-User-Email") String email
    ) throws Exception {
        Seller seller = sellerService.getSellerProfileByEmail(email);
        return new ResponseEntity<>(seller, HttpStatus.OK);
    }

    @GetMapping("/report")
    public ResponseEntity<SellerReport> getSellerReport(
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @RequestHeader(value = "Authorization", required = false) String jwt
    ) throws Exception {
        Seller seller = (email != null && !email.isBlank())
                ? sellerService.getSellerProfileByEmail(email)
                : sellerService.getSellerProfile(jwt);
        SellerReport report = sellerReportService.getSellerReport(seller);
        return new ResponseEntity<>(report, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<List<Seller>> getAllSellers(
            @RequestParam(required = false) AccountStatus status
    ) {
        List<Seller> sellers = sellerService.getAllSellers(status);
        return ResponseEntity.ok(sellers);
    }

    @PatchMapping
    public ResponseEntity<Seller> updateSeller(
            @RequestHeader(value = "X-User-Email", required = false) String email,
            @RequestHeader(value = "Authorization", required = false) String jwt,
            @RequestBody Seller seller
    ) throws Exception {
        Seller profile = (email != null && !email.isBlank())
                ? sellerService.getSellerProfileByEmail(email)
                : sellerService.getSellerProfile(jwt);
        Seller updatedSeller = sellerService.updateSeller(profile.getId(), seller);
        return ResponseEntity.ok(updatedSeller);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSeller(@PathVariable Long id) throws Exception {
        sellerService.deleteSeller(id);
        return ResponseEntity.noContent().build();
    }
}