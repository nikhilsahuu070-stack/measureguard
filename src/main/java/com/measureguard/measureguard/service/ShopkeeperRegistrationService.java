package com.measureguard.measureguard.service;

import com.measureguard.measureguard.dto.RegistrationForm;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.Shop;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ShopkeeperRegistrationService {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final MachineRepository machineRepository;
    private final PasswordEncoder passwordEncoder;

    public ShopkeeperRegistrationService(
            UserRepository userRepository,
            ShopRepository shopRepository,
            MachineRepository machineRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.shopRepository = shopRepository;
        this.machineRepository = machineRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Machine registerShopAndMachine(RegistrationForm form) {

        User owner = userRepository.findByEmail(form.getEmail()).orElse(null);

        if (owner == null) {
            owner = new User();
            owner.setName(form.getOwnerName());
            owner.setEmail(form.getEmail());
            owner.setPhone(form.getPhone());
            owner.setPasswordHash(passwordEncoder.encode(form.getPassword()));
            owner.setRole(Role.SHOPKEEPER);
            owner.setEnabled(true);
            owner = userRepository.save(owner);
        } else if (owner.getRole() != Role.SHOPKEEPER) {
            throw new IllegalArgumentException("This email is already registered with another role.");
        }

        Shop shop = new Shop();
        shop.setShopName(form.getShopName());
        shop.setAddress(form.getAddress());
        shop.setDistrict(form.getDistrict());
        shop.setState(form.getState());
        shop.setLatitude(form.getLatitude());
        shop.setLongitude(form.getLongitude());
        shop.setOwner(owner);
        shop = shopRepository.save(shop);

        Machine machine = new Machine();
        machine.setMachineCode("MG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        machine.setSerialNumber(form.getSerialNumber());
        machine.setManufacturer(form.getManufacturer());
        machine.setMachineType(form.getMachineType());
        machine.setPurchaseDate(form.getPurchaseDate());
        machine.setPurchaseDetails(form.getPurchaseDetails());
        machine.setStatus(MachineStatus.REGISTERED);
        machine.setShop(shop);

        return machineRepository.save(machine);
    }
}