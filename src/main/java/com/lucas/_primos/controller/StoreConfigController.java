package com.lucas._primos.controller;

import com.lucas._primos.dto.StoreConfigRequest;
import com.lucas._primos.dto.StoreConfigResponse;
import com.lucas._primos.service.StoreConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/store-config")
@RequiredArgsConstructor
public class StoreConfigController {

    private final StoreConfigService storeConfigService;

    @GetMapping
    public ResponseEntity<StoreConfigResponse> getConfig() {
        return ResponseEntity.ok(storeConfigService.getConfig());
    }

    @PutMapping
    public ResponseEntity<StoreConfigResponse> updateConfig(
            @Valid @RequestBody StoreConfigRequest request
    ) {
        return ResponseEntity.ok(storeConfigService.updateConfig(request));
    }
}
