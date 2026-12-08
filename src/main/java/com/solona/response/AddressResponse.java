package com.solona.response;

import com.solona.modal.Address;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressResponse {

    private Long id;
    private String name;
    private String locality;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String mobile;

    public static AddressResponse fromEntity(Address address) {
        return AddressResponse.builder()
                .id(address.getId())
                .name(address.getName())
                .locality(address.getLocality())
                .address(address.getAddress())
                .city(address.getCity())
                .state(address.getState())
                .pincode(address.getPincode())
                .mobile(address.getMobile())
                .build();
    }
}