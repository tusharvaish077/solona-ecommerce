package com.solona.repository;

import com.solona.modal.VerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {
    VerificationCode findByEmail(String email);
    VerificationCode findByOtp(String otp);
    List<VerificationCode> findAllByEmail(String email);

    VerificationCode findTopByEmailOrderByIdDesc(String email);

    VerificationCode findTopByOtpOrderByIdDesc(String otp);
}
