package com.bookloop.service.mystery;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.dto.mystery.MysteryShopResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.Store;
import com.bookloop.entity.mystery.MysteryBook;
import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.entity.mystery.MysteryShop;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.mystery.MysteryBookRepository;
import com.bookloop.repository.mystery.MysteryShopRepository;
import com.bookloop.repository.store.StoreRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MysteryShopService {

    private final MysteryConfigService configService;
    private final MysteryShopRepository shopRepository;
    private final MysteryBookRepository mysteryBookRepository;
    private final StoreRepository storeRepository;
    private final BookRepository bookRepository;
    private final EntityManager entityManager;

    @Value("${marketplace.commission.default-rate:10.00}")
    private BigDecimal phiMacDinh;

    @Transactional(readOnly = true)
    public MysteryShopResponse overview(Integer maND) {
        Store store = store(maND);
        MysteryConfig config = configService.get();
        MysteryShop shop = shopRepository.findById(store.getMaCH()).orElse(null);
        List<MysteryShopResponse.Item> sach = entityManager.createQuery("""
                        select s.maSach, t.tenSach, t.hinhAnhUrl, d.tenDanhMuc, s.giaBan, s.soLuongTon, m.soLuong
                        from Book s join s.tuaSach t join t.danhMuc d left join MysteryBook m on m.maSach = s.maSach
                        where s.cuaHang.maCH = :maCH and s.trangThaiDuyet = :duyet and s.trangThaiBan = :ban
                        order by t.tenSach
                        """, Object[].class)
                .setParameter("maCH", store.getMaCH())
                .setParameter("duyet", ApprovalStatus.DA_DUYET.name())
                .setParameter("ban", SaleStatus.DANG_BAN.name())
                .getResultList().stream()
                .map(r -> new MysteryShopResponse.Item((Integer) r[0], (String) r[1], (String) r[2], (String) r[3],
                        (BigDecimal) r[4], r[5] == null ? 0 : (Integer) r[5], r[6] == null ? 0 : (Integer) r[6],
                        ((BigDecimal) r[4]).compareTo(config.getGiaTriToiDa()) <= 0))
                .toList();
        return new MysteryShopResponse(config.isDangBat(), config.getGiaTui(), config.getGiaTriToiThieu(),
                config.getGiaTriToiDa(), phiMacDinh, shop != null && shop.agreesWith(config),
                shop != null && shop.isDangThamGia() && !shop.agreesWith(config), sach);
    }

    @Transactional
    public void join(Integer maND) {
        Store store = store(maND);
        if (!ApprovalStatus.DA_DUYET.name().equals(store.getTrangThaiDuyet())) {
            throw new BusinessException("Cửa hàng phải đang hoạt động mới tham gia được túi mù");
        }
        MysteryConfig config = configService.get();
        shopRepository.save(MysteryShop.builder()
                .maCH(store.getMaCH())
                .dangThamGia(true)
                .giaTui(config.getGiaTui())
                .giaTriToiThieu(config.getGiaTriToiThieu())
                .giaTriToiDa(config.getGiaTriToiDa())
                .dongYLuc(LocalDateTime.now())
                .build());
    }

    @Transactional
    public void leave(Integer maND) {
        shopRepository.findById(store(maND).getMaCH()).ifPresent(shop -> {
            shop.setDangThamGia(false);
            shopRepository.save(shop);
        });
    }

    @Transactional
    public void setQuantity(Integer maND, Integer maSach, int soLuong) {
        Store store = store(maND);
        MysteryConfig config = configService.get();
        if (shopRepository.findById(store.getMaCH()).filter(s -> s.agreesWith(config)).isEmpty()) {
            throw new BusinessException("Cửa hàng cần đồng ý điều kiện tham gia trước khi đưa sách vào túi mù");
        }
        Book sach = bookRepository.findByIdForUpdate(maSach)
                .filter(s -> s.getCuaHang().getMaCH().equals(store.getMaCH()))
                .orElseThrow(() -> new BusinessException("Sách không tồn tại trong cửa hàng của bạn"));
        int ton = sach.getSoLuongTon() == null ? 0 : sach.getSoLuongTon();
        if (soLuong > ton) {
            throw new BusinessException("Sách này chỉ còn " + ton + " cuốn trong kho");
        }
        if (soLuong > 0 && sach.getGiaBan().compareTo(config.getGiaTriToiDa()) > 0) {
            throw new BusinessException("Giá sách cao hơn giá trị tối đa của túi nên không ghép được");
        }
        mysteryBookRepository.save(MysteryBook.builder().maSach(maSach).soLuong(soLuong).build());
    }

    private Store store(Integer maND) {
        return storeRepository.findByChuShop_MaND(maND)
                .orElseThrow(() -> new BusinessException("Bạn chưa có cửa hàng"));
    }
}
