package com.bookloop.repository.location;

import com.bookloop.entity.location.TinhThanh;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TinhThanhRepository extends JpaRepository<TinhThanh, Integer> {
    boolean existsByTenTinh(String tenTinh);

    List<TinhThanh> findAllByOrderByTenTinhAsc();
}
