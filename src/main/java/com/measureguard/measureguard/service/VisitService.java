package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.entity.InspectionVisit;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.VisitStatus;
import com.measureguard.measureguard.repository.InspectionVisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Service
public class VisitService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final InspectionVisitRepository visitRepository;

    public VisitService(InspectionVisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    @Transactional
    public InspectionVisit startVisit(Inspection inspection, User inspector, Double latitude, Double longitude) {
        InspectionVisit visit = new InspectionVisit();
        visit.setInspection(inspection);
        visit.setInspector(inspector);
        visit.setStartTime(LocalDateTime.now());
        visit.setVisitLatitude(latitude);
        visit.setVisitLongitude(longitude);
        visit.setVisitStatus(VisitStatus.STARTED);
        return visitRepository.save(visit);
    }

    @Transactional
    public InspectionVisit completeVisit(Long inspectionId, MultipartFile photo) {
        InspectionVisit visit = visitRepository.findTopByInspectionIdOrderByIdDesc(inspectionId)
                .orElseThrow(() -> new IllegalArgumentException("Visit record not found for this inspection."));

        if (photo != null && !photo.isEmpty()) {
            String savedPath = savePhoto(photo);
            visit.setPhotoPath(savedPath);
        }

        visit.setEndTime(LocalDateTime.now());
        visit.setVisitStatus(VisitStatus.COMPLETED);
        return visitRepository.save(visit);
    }

    public InspectionVisit getVisitByInspectionId(Long inspectionId) {
        return visitRepository.findTopByInspectionIdOrderByIdDesc(inspectionId).orElse(null);
    }

    private String savePhoto(MultipartFile photo) {
        String contentType = photo.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Only JPG, PNG, or WEBP image files are allowed.");
        }

        String originalName = photo.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.')).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Invalid image file extension. Allowed: .jpg, .jpeg, .png, .webp");
        }

        try {
            Path uploadPath = Paths.get("uploads", "inspections").toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String fileName = "visit-" + UUID.randomUUID() + ext;
            Path target = uploadPath.resolve(fileName);
            Files.copy(photo.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            return "/uploads/inspections/" + fileName;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to save inspection photo: " + e.getMessage());
        }
    }

    public Double calculateDistanceMeters(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}