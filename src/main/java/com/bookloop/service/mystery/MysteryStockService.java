package com.bookloop.service.mystery;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.mystery.MysteryBook;
import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.repository.mystery.MysteryBookRepository;
import com.bookloop.repository.order.OrderItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MysteryStockService {

    private static final int SO_LAN_THU = 5;

    private final MysteryReader reader;
    private final MysteryBookRepository mysteryBookRepository;
    private final MysteryBagRepository bagRepository;
    private final OrderItemRepository orderItemRepository;
    private final BookRepository bookRepository;
    private final SecureRandom random = new SecureRandom();

    public record Line(Integer maSach, BigDecimal gia) {
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<Line> pickAndTake(Integer maND, Integer maDM, MysteryConfig config) {
        List<MysteryPicker.Candidate> sach = new ArrayList<>(reader.available(maND, config).stream()
                .filter(r -> maDM == null || maDM.equals(r.maDM()))
                .map(MysteryReader.Row::sach)
                .toList());
        for (int lan = 0; lan < SO_LAN_THU; lan++) {
            List<MysteryPicker.Candidate> tui = MysteryPicker.pick(sach, config.getGiaTriToiThieu().longValueExact(),
                    config.getGiaTriToiDa().longValueExact(), random).orElse(null);
            if (tui == null) {
                break;
            }
            List<Line> lines = tui.stream().map(s -> new Line(s.maSach(), BigDecimal.valueOf(s.gia()))).toList();
            Set<Integer> hong = lockAndCheck(lines, true);
            if (hong.isEmpty()) {
                take(lines);
                return lines;
            }
            sach.removeIf(s -> hong.contains(s.maSach()));
        }
        throw new BusinessException(maDM == null
                ? "Hiện chưa ghép được túi mù nào cho bạn. Bạn quay lại sau nhé"
                : "Thể loại này hiện không đủ sách để ghép túi. Bạn chọn thể loại khác nhé");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean takeExact(List<Line> lines) {
        if (!lockAndCheck(lines, false).isEmpty()) {
            return false;
        }
        take(lines);
        return true;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnQuota(Collection<Integer> maSachs) {
        for (Integer maSach : maSachs) {
            mysteryBookRepository.findById(maSach).ifPresent(s -> {
                s.setSoLuong(s.getSoLuong() + 1);
                mysteryBookRepository.save(s);
            });
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnQuotaOfOrder(Integer maDHCH) {
        if (bagRepository.findByDonHangCuaHang_MaDHCH(maDHCH).isPresent()) {
            returnQuota(orderItemRepository.findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(maDHCH).stream()
                    .map(i -> i.getSach().getMaSach())
                    .toList());
        }
    }

    private Set<Integer> lockAndCheck(List<Line> lines, boolean dungGia) {
        Set<Integer> hong = new HashSet<>();
        lines.stream().sorted(Comparator.comparing(Line::maSach)).forEach(line -> {
            Book sach = bookRepository.findByIdForUpdate(line.maSach()).orElse(null);
            MysteryBook dangKy = mysteryBookRepository.findById(line.maSach()).orElse(null);
            boolean dat = sach != null && dangKy != null && dangKy.getSoLuong() > 0
                    && sach.getSoLuongTon() != null && sach.getSoLuongTon() > 0
                    && SaleStatus.DANG_BAN.name().equals(sach.getTrangThaiBan())
                    && ApprovalStatus.DA_DUYET.name().equals(sach.getTrangThaiDuyet())
                    && (!dungGia || sach.getGiaBan().compareTo(line.gia()) == 0);
            if (!dat) {
                hong.add(line.maSach());
            }
        });
        return hong;
    }

    private void take(List<Line> lines) {
        for (Line line : lines) {
            Book sach = bookRepository.findByIdForUpdate(line.maSach()).orElseThrow();
            sach.setSoLuongTon(sach.getSoLuongTon() - 1);
            bookRepository.save(sach);
            MysteryBook dangKy = mysteryBookRepository.findById(line.maSach()).orElseThrow();
            dangKy.setSoLuong(dangKy.getSoLuong() - 1);
            mysteryBookRepository.save(dangKy);
        }
    }
}
