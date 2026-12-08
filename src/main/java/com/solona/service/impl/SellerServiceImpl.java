package com.solona.service.impl;

import com.solona.config.JwtProvider;
import com.solona.domain.AccountStatus;
import com.solona.domain.USER_ROLE;
import com.solona.exception.SellerException;
import com.solona.modal.Address;
import com.solona.modal.BankDetails;
import com.solona.modal.BusinessDetails;
import com.solona.modal.Seller;
import com.solona.repository.SellerRepository;
import com.solona.service.SellerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SellerServiceImpl implements SellerService {

    private static final String SELLER_PREFIX = "seller_";

    private final SellerRepository sellerRepository;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;

    private String normalizeEmail(String email) {
        if (email == null) return null;
        String trimmed = email.trim();
        return trimmed.startsWith(SELLER_PREFIX)
                ? trimmed.substring(SELLER_PREFIX.length())
                : trimmed;
    }

    @Override
    public Seller getSellerProfile(String jwt) throws Exception {
        String email = jwtProvider.getEmailfromJwtToken(jwt);
        return this.getSellerByEmail(email);
    }

    @Override
    @Transactional
    public Seller createSeller(Seller seller) throws Exception {
        String email = normalizeEmail(seller.getEmail());
        if (email == null || email.isBlank()) {
            throw new SellerException("Email is required");
        }

        Seller existingSeller = sellerRepository.findByEmail(email);
        if (existingSeller != null && existingSeller.isEmailVerified()) {
            throw new SellerException("Seller already exists with email: " + email);
        }

        // Reuse the pending row if the seller registered earlier but never verified their email
        Seller target = (existingSeller != null) ? existingSeller : new Seller();

        target.setEmail(email);
        if (seller.getPassword() != null && !seller.getPassword().isBlank()) {
            target.setPassword(passwordEncoder.encode(seller.getPassword()));
        } else if (target.getPassword() == null) {
            target.setPassword(passwordEncoder.encode(email));
        }

        target.setSellerName(seller.getSellerName());
        target.setMobile(seller.getMobile());
        target.setGSTIN(seller.getGSTIN());
        target.setRole(USER_ROLE.ROLE_SELLER);
        target.setEmailVerified(false);
        target.setAccountStatus(AccountStatus.PENDING_VERIFICATION);

        if (seller.getBusinessDetails() != null) {
            target.setBusinessDetails(seller.getBusinessDetails());
        }
        if (seller.getBankDetails() != null) {
            target.setBankDetails(seller.getBankDetails());
        }
        if (seller.getPickupAddress() != null) {
            Address incoming = seller.getPickupAddress();
            Address address = (target.getPickupAddress() != null)
                    ? target.getPickupAddress()
                    : new Address();
            address.setName(incoming.getName());
            address.setLocality(incoming.getLocality());
            address.setAddress(incoming.getAddress());
            address.setCity(incoming.getCity());
            address.setState(incoming.getState());
            address.setPincode(incoming.getPincode());
            address.setMobile(incoming.getMobile());
            target.setPickupAddress(address);
        }

        // CascadeType.ALL on Seller.pickupAddress persists Address automatically
        return sellerRepository.save(target);
    }

    @Override
    public Seller getSellerById(Long id) throws SellerException {
        return sellerRepository.findById(id)
                .orElseThrow(() -> new SellerException("Seller not found with id: " + id));
    }

    @Override
    public Seller getSellerByEmail(String email) throws Exception {
        String cleanEmail = normalizeEmail(email);
        Seller seller = sellerRepository.findByEmail(cleanEmail);
        if (seller == null) {
            throw new SellerException("Seller not found with email: " + cleanEmail);
        }
        return seller;
    }

    @Override
    public List<Seller> getAllSellers(AccountStatus status) {
        if (status == null) {
            return sellerRepository.findAll();
        }
        return sellerRepository.findByAccountStatus(status);
    }

    @Override
    @Transactional
    public Seller updateSeller(Long id, Seller seller) throws Exception {
        Seller existingSeller = this.getSellerById(id);

        if (seller.getSellerName() != null) {
            existingSeller.setSellerName(seller.getSellerName());
        }
        if (seller.getMobile() != null) {
            existingSeller.setMobile(seller.getMobile());
        }
        if (seller.getEmail() != null) {
            existingSeller.setEmail(normalizeEmail(seller.getEmail()));
        }
        if (seller.getGSTIN() != null) {
            existingSeller.setGSTIN(seller.getGSTIN());
        }

        if (seller.getBusinessDetails() != null) {
            BusinessDetails existingBiz = existingSeller.getBusinessDetails() != null
                    ? existingSeller.getBusinessDetails()
                    : new BusinessDetails();
            if (seller.getBusinessDetails().getBusinessName() != null) {
                existingBiz.setBusinessName(seller.getBusinessDetails().getBusinessName());
            }
            if (seller.getBusinessDetails().getBusinessEmail() != null) {
                existingBiz.setBusinessEmail(seller.getBusinessDetails().getBusinessEmail());
            }
            if (seller.getBusinessDetails().getBusinessMobile() != null) {
                existingBiz.setBusinessMobile(seller.getBusinessDetails().getBusinessMobile());
            }
            if (seller.getBusinessDetails().getBusinessAddress() != null) {
                existingBiz.setBusinessAddress(seller.getBusinessDetails().getBusinessAddress());
            }
            existingSeller.setBusinessDetails(existingBiz);
        }

        if (seller.getBankDetails() != null) {
            BankDetails existingBank = existingSeller.getBankDetails() != null
                    ? existingSeller.getBankDetails()
                    : new BankDetails();
            if (seller.getBankDetails().getAccountHolderName() != null) {
                existingBank.setAccountHolderName(seller.getBankDetails().getAccountHolderName());
            }
            if (seller.getBankDetails().getAccountNumber() != null) {
                existingBank.setAccountNumber(seller.getBankDetails().getAccountNumber());
            }
            if (seller.getBankDetails().getIfscCode() != null) {
                existingBank.setIfscCode(seller.getBankDetails().getIfscCode());
            }
            existingSeller.setBankDetails(existingBank);
        }

        if (seller.getPickupAddress() != null) {
            Address incoming = seller.getPickupAddress();
            Address existingAddr = existingSeller.getPickupAddress() != null
                    ? existingSeller.getPickupAddress()
                    : new Address();
            if (incoming.getName() != null) existingAddr.setName(incoming.getName());
            if (incoming.getLocality() != null) existingAddr.setLocality(incoming.getLocality());
            if (incoming.getAddress() != null) existingAddr.setAddress(incoming.getAddress());
            if (incoming.getCity() != null) existingAddr.setCity(incoming.getCity());
            if (incoming.getState() != null) existingAddr.setState(incoming.getState());
            if (incoming.getPincode() != null) existingAddr.setPincode(incoming.getPincode());
            if (incoming.getMobile() != null) existingAddr.setMobile(incoming.getMobile());
            existingSeller.setPickupAddress(existingAddr);
        }

        return sellerRepository.save(existingSeller);
    }

    @Override
    public void deleteSeller(Long id) throws Exception {
        Seller seller = this.getSellerById(id);
        sellerRepository.delete(seller);
    }

    @Override
    @Transactional
    public Seller verifyEmail(String email, String otp) throws Exception {
        Seller seller = getSellerByEmail(email);
        seller.setEmailVerified(true);
        // Set ACTIVE upon email verification (keep PENDING_VERIFICATION if you require manual admin approval)
        seller.setAccountStatus(AccountStatus.ACTIVE);
        return sellerRepository.save(seller);
    }

    @Override
    public Seller updateSellerAccoutnStatus(Long sellerId, AccountStatus status) throws Exception {
        Seller seller = getSellerById(sellerId);
        seller.setAccountStatus(status);
        return sellerRepository.save(seller);
    }

    @Override
    public Seller getSellerProfileByEmail(String email) throws Exception {
        return getSellerByEmail(email);
    }
}