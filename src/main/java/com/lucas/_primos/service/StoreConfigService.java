package com.lucas._primos.service;

import com.lucas._primos.domain.StoreConfig;
import com.lucas._primos.dto.StoreConfigRequest;
import com.lucas._primos.dto.StoreConfigResponse;
import com.lucas._primos.repository.StoreConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class StoreConfigService {

    private final StoreConfigRepository storeConfigRepository;

    @Transactional
    public StoreConfig getOrCreateEntity() {
        return storeConfigRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> {
                    StoreConfig defaultConfig = new StoreConfig();
                    defaultConfig.setOpen(true);
                    defaultConfig.setDeliveryFee(BigDecimal.ZERO);
                    return storeConfigRepository.save(defaultConfig);
                });
    }

    @Transactional
    public StoreConfigResponse getConfig() {
        return StoreConfigResponse.from(getOrCreateEntity());
    }

    @Transactional
    public StoreConfigResponse updateConfig(StoreConfigRequest request) {
        StoreConfig config = getOrCreateEntity();
        config.setOpen(request.isOpen());
        config.setDeliveryFee(request.deliveryFee());
        return StoreConfigResponse.from(storeConfigRepository.save(config));
    }
}
