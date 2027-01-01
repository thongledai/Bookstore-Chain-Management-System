package com.bookloop.service.membership;

import com.bookloop.entity.membership.MemberProfile;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.membership.MemberProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Component
public class MemberProfileStore {

    private final MemberProfileRepository profileRepository;
    private final TransactionTemplate newTransaction;

    public MemberProfileStore(MemberProfileRepository profileRepository, PlatformTransactionManager transactionManager) {
        this.profileRepository = profileRepository;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MemberProfile lock(Integer maND) {
        ensure(maND);
        return profileRepository.findByIdForUpdate(maND)
                .orElseThrow(() -> new BusinessException("Không mở được hồ sơ hội viên"));
    }

    private void ensure(Integer maND) {
        if (profileRepository.existsById(maND)) {
            return;
        }
        try {
            newTransaction.executeWithoutResult(status -> {
                if (!profileRepository.existsById(maND)) {
                    profileRepository.saveAndFlush(MemberProfile.builder()
                            .maND(maND)
                            .ngayTao(LocalDateTime.now())
                            .build());
                }
            });
        } catch (DataIntegrityViolationException ex) {
            if (!profileRepository.existsById(maND)) {
                throw ex;
            }
        }
    }
}
