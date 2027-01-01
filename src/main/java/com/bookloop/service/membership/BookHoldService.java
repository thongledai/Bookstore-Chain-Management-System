package com.bookloop.service.membership;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.membership.HoldStatus;
import com.bookloop.dto.membership.HoldResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.membership.BookHold;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.membership.BookHoldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookHoldService {

    private static final List<HoldStatus> DANG_MO = List.of(HoldStatus.DANG_CHO, HoldStatus.DANG_GIU);
    private static final DateTimeFormatter GIO_NGAY = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM");

    private final BookHoldRepository holdRepository;
    private final BookRepository bookRepository;
    private final MembershipService membershipService;
    private final MembershipNotifier notifier;

    @Transactional(readOnly = true)
    public int heldQuantity(Integer maND, Integer maSach) {
        return holdRepository.existsByMaNDAndSach_MaSachAndTrangThaiAndGiuDenAfter(
                maND, maSach, HoldStatus.DANG_GIU, LocalDateTime.now()) ? 1 : 0;
    }

    @Transactional(readOnly = true)
    public HoldResponse state(Integer maND, Integer maSach) {
        boolean hoiVien = membershipService.activeUntil(maND).isPresent();
        return holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(maND, maSach, DANG_MO)
                .map(g -> response(g, hoiVien))
                .orElseGet(() -> new HoldResponse(hoiVien, null, null, 0, maSach, null));
    }

    @Transactional(readOnly = true)
    public List<HoldResponse> list(Integer maND) {
        return holdRepository.findAllByMaNDAndTrangThaiInOrderByMaGiuDesc(maND, DANG_MO).stream()
                .map(g -> response(g, true))
                .toList();
    }

    @Transactional
    public HoldResponse register(Integer maND, Integer maSach) {
        membershipService.requireActive(maND);
        Book sach = lock(maSach);
        if (!onSale(sach)) {
            throw new BusinessException("Sách hiện không còn được bán");
        }
        if (sach.getCuaHang().getChuShop() != null && maND.equals(sach.getCuaHang().getChuShop().getMaND())) {
            throw new BusinessException("Bạn không thể giữ sách của chính cửa hàng mình");
        }
        if (holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(maND, maSach, DANG_MO).isEmpty()) {
            if (stock(sach) > 0) {
                throw new BusinessException("Sách đang còn hàng, bạn đặt mua ngay được");
            }
            if (holdRepository.countByMaNDAndTrangThai(maND, HoldStatus.DANG_CHO) >= MembershipRules.SO_SACH_CHO_TOI_DA) {
                throw new BusinessException(
                        "Bạn đang chờ tối đa " + MembershipRules.SO_SACH_CHO_TOI_DA + " cuốn. Bỏ bớt một cuốn rồi thử lại");
            }
            holdRepository.saveAndFlush(BookHold.builder()
                    .maND(maND)
                    .sach(sach)
                    .trangThai(HoldStatus.DANG_CHO)
                    .ngayTao(LocalDateTime.now())
                    .build());
        }
        return state(maND, maSach);
    }

    @Transactional
    public HoldResponse cancel(Integer maND, Integer maSach) {
        Book sach = lock(maSach);
        holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(maND, maSach, DANG_MO)
                .ifPresent(g -> {
                    boolean dangGiu = g.getTrangThai() == HoldStatus.DANG_GIU;
                    g.setTrangThai(HoldStatus.DA_HUY);
                    holdRepository.saveAndFlush(g);
                    if (dangGiu) {
                        changeStock(sach, 1);
                        allocate(sach);
                    }
                });
        return state(maND, maSach);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void allocate(Book sach) {
        int ton = stock(sach);
        if (ton <= 0 || !onSale(sach)) {
            return;
        }
        int daGiu = 0;
        LocalDateTime now = LocalDateTime.now();
        for (BookHold g : holdRepository.findAllBySach_MaSachAndTrangThaiOrderByMaGiuAsc(
                sach.getMaSach(), HoldStatus.DANG_CHO)) {
            if (daGiu == ton) {
                break;
            }
            LocalDateTime hetHoiVien = membershipService.activeUntil(g.getMaND()).orElse(null);
            if (hetHoiVien == null) {
                continue;
            }
            g.setTrangThai(HoldStatus.DANG_GIU);
            g.setGiuDen(MembershipRules.holdUntil(now, hetHoiVien));
            holdRepository.save(g);
            daGiu++;
            notifier.toMember(g.getMaND(), "HOI_VIEN_CO_SACH", "Sách bạn chờ đã có lại",
                    "BookLoop giữ cho bạn 1 cuốn \"" + sach.getTenSach() + "\" đến "
                            + g.getGiuDen().format(GIO_NGAY) + ".", "/books/" + sach.getMaSach());
        }
        if (daGiu > 0) {
            changeStock(sach, -daGiu);
            if (sach.getCuaHang().getChuShop() != null) {
                notifier.toShopOwner(sach.getCuaHang().getChuShop().getMaND(), "Đã giữ sách cho hội viên",
                        daGiu + " cuốn \"" + sach.getTenSach() + "\" được giữ cho hội viên đặt trước, "
                                + "nên tồn kho hiển thị ít đi " + daGiu + ". Quá hạn không mua thì sách tự trả về kho.");
            }
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void useHold(Integer maND, Book sach) {
        holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(
                        maND, sach.getMaSach(), List.of(HoldStatus.DANG_GIU))
                .filter(g -> g.getGiuDen().isAfter(LocalDateTime.now()))
                .ifPresent(g -> {
                    g.setTrangThai(HoldStatus.DA_DUNG);
                    holdRepository.save(g);
                    changeStock(sach, 1);
                });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void closeAfterOrder(Integer maND, Integer maSach) {
        LocalDateTime now = LocalDateTime.now();
        holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(
                        maND, maSach, List.of(HoldStatus.DA_DUNG))
                .filter(g -> g.getGiuDen().isAfter(now))
                .ifPresent(g -> {
                    g.setGiuDen(now);
                    holdRepository.save(g);
                });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void restoreAfterPayment(Integer maND, Integer maSach) {
        Book sach = lock(maSach);
        holdRepository.findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(
                        maND, maSach, List.of(HoldStatus.DA_DUNG))
                .filter(g -> g.getGiuDen().isAfter(LocalDateTime.now()) && stock(sach) > 0)
                .ifPresent(g -> {
                    g.setTrangThai(HoldStatus.DANG_GIU);
                    holdRepository.save(g);
                    changeStock(sach, -1);
                });
        allocate(sach);
    }

    @Transactional
    public void refresh(Integer maSach) {
        Book sach = lock(maSach);
        LocalDateTime now = LocalDateTime.now();
        for (BookHold g : holdRepository.findAllBySach_MaSachAndTrangThaiOrderByMaGiuAsc(maSach, HoldStatus.DANG_GIU)) {
            if (!g.getGiuDen().isAfter(now)) {
                g.setTrangThai(HoldStatus.HET_HAN);
                holdRepository.save(g);
                changeStock(sach, 1);
            }
        }
        holdRepository.flush();
        allocate(sach);
    }

    @Transactional(readOnly = true)
    public Set<Integer> booksToRefresh() {
        Set<Integer> ids = new LinkedHashSet<>(
                holdRepository.findBooksWithExpired(HoldStatus.DANG_GIU, LocalDateTime.now()));
        ids.addAll(holdRepository.findBooksWaitingInStock(HoldStatus.DANG_CHO));
        return ids;
    }

    private HoldResponse response(BookHold g, boolean hoiVien) {
        long viTri = g.getTrangThai() == HoldStatus.DANG_CHO
                ? holdRepository.countBySach_MaSachAndTrangThaiAndMaGiuLessThanEqual(
                        g.getSach().getMaSach(), HoldStatus.DANG_CHO, g.getMaGiu())
                : 0;
        return new HoldResponse(hoiVien, g.getTrangThai().name(), g.getGiuDen(), viTri,
                g.getSach().getMaSach(), g.getSach().getTenSach());
    }

    private Book lock(Integer maSach) {
        return bookRepository.findByIdForUpdate(maSach)
                .orElseThrow(() -> new BusinessException("Sách không tồn tại"));
    }

    private void changeStock(Book sach, int chenhLech) {
        sach.setSoLuongTon(stock(sach) + chenhLech);
        bookRepository.save(sach);
    }

    private static int stock(Book sach) {
        return sach.getSoLuongTon() == null ? 0 : sach.getSoLuongTon();
    }

    private static boolean onSale(Book sach) {
        return ApprovalStatus.DA_DUYET.name().equals(sach.getTrangThaiDuyet())
                && SaleStatus.DANG_BAN.name().equals(sach.getTrangThaiBan())
                && sach.tuaSachVaDanhMucDangBan()
                && ApprovalStatus.DA_DUYET.name().equals(sach.getCuaHang().getTrangThaiDuyet());
    }
}
