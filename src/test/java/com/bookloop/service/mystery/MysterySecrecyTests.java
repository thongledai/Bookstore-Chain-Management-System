package com.bookloop.service.mystery;

import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.dto.order.StoreOrderResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.BookTitle;
import com.bookloop.entity.catalog.Store;
import com.bookloop.entity.mystery.MysteryBag;
import com.bookloop.entity.order.OrderItem;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.repository.order.OrderCancellationRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.repository.shipping.ShipmentHistoryRepository;
import com.bookloop.repository.shipping.ShipmentRepository;
import com.bookloop.repository.system.ReviewRepository;
import com.bookloop.service.order.OrderMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysterySecrecyTests {

    private final StoreOrder order = StoreOrder.builder().maDHCH(1)
            .cuaHang(Store.builder().maCH(1).build())
            .donViVanChuyen(ShippingCarrier.builder().maDVVC(1).build())
            .ngayGiao(LocalDateTime.now()).build();
    private final MysteryBag bag = MysteryBag.builder()
            .donHangCuaHang(order)
            .giaTui(BigDecimal.valueOf(100_000))
            .giaTriCamKet(BigDecimal.valueOf(100_000))
            .tongGiaTri(BigDecimal.valueOf(95_000))
            .build();
    private final OrderItem item = OrderItem.builder()
            .maCTDH(5)
            .donHangCuaHang(order)
            .sach(Book.builder().maSach(9).tuaSach(BookTitle.builder().tenSach("Sách bí mật").build()).build())
            .soLuong(1)
            .build();
    private final OrderMapper mapper = new OrderMapper(
            repository(OrderItemRepository.class, List.of(item)),
            repository(ShipmentRepository.class, List.of()),
            repository(ShipmentHistoryRepository.class, List.of()),
            repository(ReviewRepository.class, List.of()),
            repository(OrderCancellationRepository.class, List.of()),
            repository(ReturnRequestRepository.class, List.of()),
            new ReturnPolicy(3, 48),
            repository(MysteryBagRepository.class, List.of(bag)));

    @Test
    void khachKhongThaySachTruocKhiMoTui() {
        for (String trangThai : List.of("CHO_XU_LY", "DA_XAC_NHAN", "DANG_LAY_HANG", "DA_LAY_HANG", "DANG_GIAO", "DA_GIAO")) {
            order.setTrangThaiDonHang(trangThai);
            StoreOrderResponse response = forCustomer();
            assertTrue(response.getItems().isEmpty());
            assertNull(response.getTuiMu().tongGiaTri());
            assertFalse(response.isCoTheTraHang());
            assertEquals("DA_GIAO".equals(trangThai), response.getTuiMu().coTheMo());
        }
    }

    @Test
    void moTuiThiThaySachVaTongGiaTri() {
        order.setTrangThaiDonHang("DA_GIAO");
        bag.setNgayMo(LocalDateTime.now());
        StoreOrderResponse response = forCustomer();
        assertEquals("Sách bí mật", response.getItems().get(0).getTenSach());
        assertEquals(BigDecimal.valueOf(95_000), response.getTuiMu().tongGiaTri());
        assertTrue(response.isCoTheTraHang());
    }

    @Test
    void nguoiBanLuonThaySachDeDongGoi() {
        order.setTrangThaiDonHang("CHO_XU_LY");
        assertEquals("Sách bí mật", mapper.toStoreOrderResponse(order, null).getItems().get(0).getTenSach());
    }

    private StoreOrderResponse forCustomer() {
        return mapper.toStoreOrderResponses(List.of(order)).get(0);
    }

    @SuppressWarnings("unchecked")
    private static <T> T repository(Class<T> type, List<?> rows) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
                method.getReturnType() == Optional.class ? rows.stream().findFirst() : rows);
    }
}
