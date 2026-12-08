package com.solona.service.impl;

import com.solona.exception.UserException;
import com.solona.modal.Seller;
import com.solona.modal.VerificationCode;
import com.solona.repository.SellerRepository;
import com.solona.repository.VerificationCodeRepository;
import com.solona.request.LoginRequest;
import com.solona.response.AuthResponse;
import com.solona.request.SignupRequest;
import com.solona.config.JwtProvider;
import com.solona.domain.USER_ROLE;
import com.solona.modal.Cart;
import com.solona.modal.User;
import com.solona.repository.CartRepository;
import com.solona.repository.UserRepository;
import com.solona.service.AuthService;
import com.solona.service.EmailService;
import com.solona.utils.OtpUtil;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {


    private final UserRepository userRepository;

    private final SellerRepository sellerRepository;

    private final PasswordEncoder passwordEncoder;

    private final CartRepository cartRepository;

    private final JwtProvider jwtProvider;

    private final VerificationCodeRepository verificationCodeRepository;

    private final EmailService emailService;

    private final CustomUserService customUserService;

    @Override
    public void sentLoginOtp(String email, USER_ROLE role) throws UserException, MessagingException {
        String SIGNING_PREFIX = "signing_";

        if (email.startsWith(SIGNING_PREFIX)) {
            email = email.substring(SIGNING_PREFIX.length());

            if (USER_ROLE.ROLE_SELLER.equals(role)) {
                Seller seller = sellerRepository.findByEmail(email);
                if (seller == null) {
                    throw new UserException("Seller does not exist with provided email");
                }
                if (!seller.isEmailVerified()) {
                    throw new UserException("Please verify your seller email before logging in");
                }
            } else {
                User user = userRepository.findByEmail(email);
                if (user == null) {
                    throw new UserException("User does not exist with provided email");
                }
            }
        }

        VerificationCode isExist = verificationCodeRepository.findByEmail(email);
        if (isExist != null) {
            verificationCodeRepository.delete(isExist);
        }

        String otp = OtpUtil.generateOtp();
        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setOtp(otp);
        verificationCode.setEmail(email);
        verificationCodeRepository.save(verificationCode);

        String subject = "Solona Ecommerce Login/Signup OTP";
        String text = "Your login OTP is: " + otp;
        emailService.sendVerificationOtpEmail(email, otp, subject, text);
    }

    @Override
    public String createUser(SignupRequest req) throws Exception {

        VerificationCode verificationCode = verificationCodeRepository.findByEmail(req.getEmail());

        if(verificationCode == null || !verificationCode.getOtp().equals(req.getOtp())){
            throw new Exception("Wrong Otp ...");
        }
        User user = userRepository.findByEmail(req.getEmail());

        if(user == null){
            User createdUser = new User();
            createdUser.setEmail(req.getEmail());
            createdUser.setFullName(req.getFullName());
            createdUser.setRole(USER_ROLE.ROLE_CUSTOMER);
            createdUser.setMobile(req.getMobileNumber());
            createdUser.setPassword(passwordEncoder.encode(req.getPassword()));

            user = userRepository.save(createdUser);
            Cart cart = new Cart();
            cart.setUser(user);
            cartRepository.save(cart);
        }
        else if(user!=null){
            throw new Exception("User already Exist with email Id - "+req.getEmail());
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(USER_ROLE.ROLE_CUSTOMER.toString()));

        Authentication authentication = new UsernamePasswordAuthenticationToken(req.getEmail(), null,authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return jwtProvider.generateToken(authentication);
    }

    @Override
    public AuthResponse signing(LoginRequest req) throws Exception {
        String username =req.getEmail();
        String otp = req.getOtp();
        //System.out.println(req);
        Authentication authentication = authenticate(username, otp);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = jwtProvider.generateToken(authentication);
        AuthResponse authResponse = new AuthResponse();
        authResponse.setJwt(token);
        authResponse.setMessage("Login Success");

        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        String rolename = authorities.isEmpty()?null:authorities.iterator().next().getAuthority();
        System.out.println("role from the debug" +rolename);
        authResponse.setRole(USER_ROLE.valueOf(rolename));

        return authResponse;
    }

    private Authentication authenticate(String username, String otp) throws Exception {
        UserDetails userDetails = customUserService.loadUserByUsername(username);
        if (userDetails == null) {
            throw new BadCredentialsException("Invalid username");
        }

        String SELLER_PREFIX = "seller_";
        boolean isSeller = username.startsWith(SELLER_PREFIX);
        String cleanEmail = isSeller ? username.substring(SELLER_PREFIX.length()) : username;

        if (isSeller) {
            Seller seller = sellerRepository.findByEmail(cleanEmail);
            if (seller == null || !seller.isEmailVerified()) {
                throw new BadCredentialsException("Please verify your seller email before logging in");
            }
        }

        VerificationCode verificationCode = verificationCodeRepository.findByEmail(cleanEmail);
        if (verificationCode == null || !verificationCode.getOtp().equals(otp)) {
            throw new BadCredentialsException("Invalid OTP");
        }

        verificationCodeRepository.delete(verificationCode);

        return new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
    }
}
