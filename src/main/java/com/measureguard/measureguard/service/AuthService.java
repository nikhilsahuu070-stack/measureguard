package com.measureguard.measureguard.service;

import com.measureguard.measureguard.dto.OwnerRegistrationDto;
import com.measureguard.measureguard.entity.Shop;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       ShopRepository shopRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.shopRepository = shopRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void registerBusinessOwner(OwnerRegistrationDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        User owner = new User();
        owner.setName(dto.getOwnerName());
        owner.setEmail(dto.getEmail());
        owner.setPhone(dto.getPhone());
        owner.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        owner.setRole(Role.SHOPKEEPER);
        owner.setEnabled(true);
        owner = userRepository.save(owner);

        Shop shop = new Shop();
        shop.setShopName(dto.getShopName());
        shop.setAddress(dto.getAddress());
        shop.setDistrict(dto.getDistrict());
        shop.setState(dto.getState());
        shop.setLatitude(dto.getLatitude());
        shop.setLongitude(dto.getLongitude());
        shop.setOwner(owner);
        shopRepository.save(shop);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Logged-in user not found."));
    }
}