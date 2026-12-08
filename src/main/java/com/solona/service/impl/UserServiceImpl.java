package com.solona.service.impl;

import com.solona.config.JwtProvider;
import com.solona.modal.Address;
import com.solona.modal.User;
import com.solona.repository.AddressRepository;
import com.solona.repository.UserRepository;
import com.solona.request.AddressRequest;
import com.solona.response.AddressResponse;
import com.solona.response.ApiResponse;
import com.solona.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final JwtProvider jwtProvider;

    @Override
    public User findUserByJwtToken(String jwt) throws Exception {
        String email = jwtProvider.getEmailfromJwtToken(jwt);
        return this.findUserByEmail(email);
    }

    @Override
    public User findUserByEmail(String email) throws Exception {
        User user = userRepository.findByEmail(email);
        System.out.println(email);
        if (user == null) {
            throw new Exception("User not found with email - " + email);
        }
        return user;
    }

    @Override
    public List<AddressResponse> getUserAddresses(String email) throws Exception {
        User user = this.findUserByEmail(email);
        return user.getAddress()
                .stream()
                .map(AddressResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public AddressResponse addUserAddress(String email, AddressRequest request) throws Exception {
        User user = this.findUserByEmail(email);

        Address address = new Address();
        address.setName(request.getName());
        address.setLocality(request.getLocality());
        address.setAddress(request.getAddress());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPincode(request.getPincode());
        address.setMobile(request.getMobile());

        Address savedAddress = addressRepository.save(address);
        user.getAddress().add(savedAddress);
        userRepository.save(user);

        return AddressResponse.fromEntity(savedAddress);
    }

    @Override
    @Transactional
    public AddressResponse updateUserAddress(String email, Long addressId, AddressRequest request) throws Exception {
        User user = this.findUserByEmail(email);

        Address address = user.getAddress()
                .stream()
                .filter(a -> a.getId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new Exception("Address not found with id - " + addressId));

        address.setName(request.getName());
        address.setLocality(request.getLocality());
        address.setAddress(request.getAddress());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPincode(request.getPincode());
        address.setMobile(request.getMobile());

        Address updatedAddress = addressRepository.save(address);
        return AddressResponse.fromEntity(updatedAddress);
    }

    @Override
    @Transactional
    public ApiResponse deleteUserAddress(String email, Long addressId) throws Exception {
        User user = this.findUserByEmail(email);

        Address address = user.getAddress()
                .stream()
                .filter(a -> a.getId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new Exception("Address not found with id - " + addressId));

        user.getAddress().remove(address);
        userRepository.save(user);
        addressRepository.delete(address);

        ApiResponse res = new ApiResponse();
        res.setMessage("Address deleted successfully");
        return res;
    }
}