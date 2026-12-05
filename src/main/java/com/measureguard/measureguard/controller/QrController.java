package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.service.QrCodeService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class QrController {

    private final QrCodeService qrCodeService;

    public QrController(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @GetMapping(value = "/public/qr/machine/{machineCode}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getMachineQr(@PathVariable String machineCode) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String verifyUrl = baseUrl + "/verify/machine/" + machineCode;
        return ResponseEntity.ok(qrCodeService.generateQrPng(verifyUrl, 240, 240));
    }

    @GetMapping(value = "/public/qr/certificate/{certificateNumber}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getCertificateQr(@PathVariable String certificateNumber) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String verifyUrl = baseUrl + "/verify/certificate/" + certificateNumber;
        return ResponseEntity.ok(qrCodeService.generateQrPng(verifyUrl, 220, 220));
    }
}