package com.measureguard.measureguard.service;

import com.measureguard.measureguard.dto.MachineRegistrationDto;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.Shop;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.util.FileUploadUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class MachineService {

    private final MachineRepository machineRepository;
    private final ShopRepository shopRepository;
    private final FileUploadUtil fileUploadUtil;

    public MachineService(MachineRepository machineRepository,
                          ShopRepository shopRepository,
                          FileUploadUtil fileUploadUtil) {
        this.machineRepository = machineRepository;
        this.shopRepository = shopRepository;
        this.fileUploadUtil = fileUploadUtil;
    }

    @Transactional
    public Machine registerMachine(MachineRegistrationDto dto, MultipartFile photo, User owner) {
        Shop shop = shopRepository.findById(dto.getShopId())
                .orElseThrow(() -> new IllegalArgumentException("Selected shop not found."));

        if (!shop.getOwner().getId().equals(owner.getId())) {
            throw new IllegalArgumentException("You can only register instruments for your own shop.");
        }

        String photoPath = fileUploadUtil.saveImage(photo, "machines", "machine");

        Machine machine = new Machine();
        machine.setMachineCode("MG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        machine.setMachineType(dto.getMachineType());
        machine.setManufacturer(dto.getManufacturer());
        machine.setModel(dto.getModel());
        machine.setSerialNumber(dto.getSerialNumber());
        machine.setCapacity(dto.getCapacity());
        machine.setAccuracyDivision(dto.getAccuracyDivision());
        machine.setPurchaseDate(dto.getPurchaseDate());
        machine.setPurchaseDetails(dto.getPurchaseDetails());
        machine.setPhotoPath(photoPath);
        machine.setLatitude(dto.getLatitude() != null ? dto.getLatitude() : shop.getLatitude());
        machine.setLongitude(dto.getLongitude() != null ? dto.getLongitude() : shop.getLongitude());
        machine.setStatus(MachineStatus.REGISTERED);
        machine.setShop(shop);

        return machineRepository.save(machine);
    }

    public List<Machine> getMachinesByOwnerEmail(String email) {
        return machineRepository.findByShopOwnerEmailOrderByIdDesc(email);
    }

    public Machine getMachineForOwner(Long machineId, Long ownerId) {
        Machine machine = machineRepository.findWithDetailsById(machineId)
                .orElseThrow(() -> new IllegalArgumentException("Instrument not found."));
        if (!machine.getShop().getOwner().getId().equals(ownerId)) {
            throw new IllegalArgumentException("You do not have access to this instrument.");
        }
        return machine;
    }
}