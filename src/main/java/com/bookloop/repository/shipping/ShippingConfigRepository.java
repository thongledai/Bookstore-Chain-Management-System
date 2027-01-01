package com.bookloop.repository.shipping;

import com.bookloop.entity.shipping.ShippingConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShippingConfigRepository extends JpaRepository<ShippingConfig, Integer> {
}
