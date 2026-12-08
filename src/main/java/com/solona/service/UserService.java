package com.solona.service;

import com.solona.modal.User;
import com.solona.request.AddressRequest;
import com.solona.response.AddressResponse;
import com.solona.response.ApiResponse;

import java.util.List;

public interface UserService {
    User findUserByJwtToken(String jwt) throws Exception;
    User findUserByEmail(String email) throws Exception;
    List<AddressResponse> getUserAddresses(String email) throws Exception;
    AddressResponse addUserAddress(String email, AddressRequest request) throws Exception;
    AddressResponse updateUserAddress(String email, Long addressId, AddressRequest request) throws Exception;
    ApiResponse deleteUserAddress(String email, Long addressId) throws Exception;
}
