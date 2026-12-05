package com.measureguard.measureguard.config;

import com.measureguard.measureguard.entity.Shop;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class InspectorDataInitializer {

    @Bean
    public CommandLineRunner seedDefaultUsers(
            UserRepository userRepository,
            ShopRepository shopRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            createIfMissing(userRepository, passwordEncoder,
                    "Test Inspector", "inspector@measureguard.com", "9999999999", "Inspector@123", Role.INSPECTOR);
            createIfMissing(userRepository, passwordEncoder,
                    "System Admin", "admin@measureguard.com", "9999999998", "Admin@123", Role.ADMIN);
            createIfMissing(userRepository, passwordEncoder,
                    "Approved Testing Center", "gatc@measureguard.com", "9999999997", "Gatc@123", Role.GATC);

            User demoShopkeeper = createIfMissing(userRepository, passwordEncoder,
                    "Demo Shopkeeper", "shopkeeper@measureguard.com", "9999999996", "Shop@123", Role.SHOPKEEPER);

            if (shopRepository.findByOwnerId(demoShopkeeper.getId()).isEmpty()) {
                Shop shop = new Shop();
                shop.setShopName("Demo Kirana & Grains");
                shop.setAddress("Main Market Road");
                shop.setDistrict("Gotegaon");
                shop.setState("Madhya Pradesh");
                shop.setLatitude(23.0330);
                shop.setLongitude(79.4830);
                shop.setOwner(demoShopkeeper);
                shopRepository.save(shop);
            }
        };
    }

    private User createIfMissing(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String name,
            String email,
            String phone,
            String rawPassword,
            Role role) {
        User user = userRepository.findByEmail(email).orElseGet(User::new);
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }
}