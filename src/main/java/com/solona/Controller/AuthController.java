package com.solona.Controller;

import com.solona.domain.USER_ROLE;
import com.solona.exception.UserException;
import com.solona.request.LoginOtpRequest;
import com.solona.request.LoginRequest;
import com.solona.response.ApiResponse;
import com.solona.response.AuthResponse;
import com.solona.request.SignupRequest;
import com.solona.repository.UserRepository;
import com.solona.service.AuthService;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor

public class AuthController {

    private final UserRepository userRepository;
    private final AuthService authService;
    @PostMapping("/api/auth/signup")
    public ResponseEntity<AuthResponse>createUserHandler(@RequestBody SignupRequest req) throws Exception {

        String jwt = authService.createUser(req);
        AuthResponse res = new AuthResponse();
        res.setJwt(jwt);
        res.setMessage("register success");
        res.setRole(USER_ROLE.ROLE_CUSTOMER);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/api/auth/sent/login-signup-otp")
    public ResponseEntity<ApiResponse> createUserHandler(@RequestBody LoginOtpRequest req) throws Exception {
        ApiResponse res = new ApiResponse();
        try {
            authService.sentLoginOtp(req.getEmail(), req.getRole());
            res.setMessage("Otp sent successfully");
            System.out.println("Otp sent successfully");
            return ResponseEntity.ok(res);
        } catch (UserException e) {
            System.out.println(e.getMessage());
            res.setMessage("User does not exist, Please Sign Up");
            return new ResponseEntity<>(res, HttpStatus.NOT_FOUND);
        }
    }

    @PostMapping("/api/auth/signin")
    public ResponseEntity<AuthResponse> loginHandler(
            @RequestBody LoginRequest req
            ) throws Exception{
        AuthResponse authResponse = authService.signing(req);
        return ResponseEntity.ok(authResponse);
    }
}
