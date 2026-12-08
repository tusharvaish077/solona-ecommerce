package com.solona.Controller;

import com.solona.modal.User;
import com.solona.request.AddressRequest;
import com.solona.response.AddressResponse;
import com.solona.response.ApiResponse;
import com.solona.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<User> getUserProfileHandler(
            @RequestHeader("X-User-Email") String email
    ) throws Exception {
        User user = userService.findUserByEmail(email);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/addresses")
    public ResponseEntity<List<AddressResponse>> getUserAddresses(
            @RequestHeader("X-User-Email") String email
    ) throws Exception {
        List<AddressResponse> addresses = userService.getUserAddresses(email);
        return ResponseEntity.ok(addresses);
    }

    @PostMapping("/addresses")
    public ResponseEntity<AddressResponse> addUserAddress(
            @RequestHeader("X-User-Email") String email,
            @Valid @RequestBody AddressRequest request
    ) throws Exception {
        AddressResponse response = userService.addUserAddress(email, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<AddressResponse> updateUserAddress(
            @RequestHeader("X-User-Email") String email,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request
    ) throws Exception {
        AddressResponse response = userService.updateUserAddress(email, addressId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse> deleteUserAddress(
            @RequestHeader("X-User-Email") String email,
            @PathVariable Long addressId
    ) throws Exception {
        userService.deleteUserAddress(email, addressId);
        ApiResponse res = new ApiResponse();
        res.setMessage("Address deleted successfully");
        return ResponseEntity.ok(res);
    }
}