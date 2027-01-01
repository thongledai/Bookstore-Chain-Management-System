package com.bookloop.repository.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bookloop.entity.identity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsBySoDienThoai(String soDienThoai);

    boolean existsBySoDienThoaiAndMaNDNot(
            String soDienThoai,
            Integer maND
    );
}