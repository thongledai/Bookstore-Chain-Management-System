package com.bookloop.config;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BookPostColumnUpgrade implements ApplicationRunner {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        entityManager.createNativeQuery("""
                IF COL_LENGTH('bai_dang', 'noi_dung') BETWEEN 1 AND 5999
                    ALTER TABLE bai_dang ALTER COLUMN noi_dung NVARCHAR(3000) NOT NULL
                """).executeUpdate();
    }
}
