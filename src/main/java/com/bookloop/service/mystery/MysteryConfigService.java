package com.bookloop.service.mystery;

import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.repository.mystery.MysteryConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class MysteryConfigService {

    private final MysteryConfigRepository configRepository;

    @Transactional(readOnly = true)
    public MysteryConfig get() {
        return configRepository.findById(MysteryConfig.ID).orElseGet(MysteryConfigService::macDinh);
    }

    public static MysteryConfig macDinh() {
        return MysteryConfig.builder()
                .maCauHinh(MysteryConfig.ID)
                .dangBat(true)
                .giaTui(BigDecimal.valueOf(100_000))
                .giaTriToiThieu(BigDecimal.valueOf(100_000))
                .giaTriToiDa(BigDecimal.valueOf(150_000))
                .build();
    }
}
