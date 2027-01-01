package com.bookloop.service.catalog;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.dto.catalog.BookMatchResponse;
import com.bookloop.dto.catalog.BookNeedRequest;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.BookTitle;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tìm sách theo nhu cầu: chấm điểm mọi sách đang bán còn hàng, mỗi tựa chỉ lấy một cửa hàng hợp nhất. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookRecommendService {

    private static final int DO_HOP_TOI_THIEU = 50;
    private static final int SO_KET_QUA = 12;

    private final BookRepository bookRepository;

    private record UngVien(Book sach, BookNeedMatcher.KetQua ketQua) {
    }

    public List<BookMatchResponse> recommend(BookNeedRequest nhuCau) {
        if (nhuCau.trong()) {
            throw new BusinessException("Hãy trả lời ít nhất một câu hỏi");
        }
        if (nhuCau.thoiGian() != null && nhuCau.phutMoiNgay() == null) {
            throw new BusinessException("Hãy cho biết mỗi ngày bạn đọc được bao lâu");
        }
        if (nhuCau.giaTu() != null && nhuCau.giaDen() != null && nhuCau.giaTu().compareTo(nhuCau.giaDen()) > 0) {
            throw new BusinessException("Giá từ không được lớn hơn giá đến");
        }
        List<UngVien> xepHang = bookRepository.findPublic(ApprovalStatus.DA_DUYET.name(), SaleStatus.DANG_BAN.name())
                .stream()
                .filter(s -> s.getSoLuongTon() != null && s.getSoLuongTon() > 0 && s.getGiaBan() != null)
                // Tựa chưa gắn nhãn thì không có căn cứ để gợi ý.
                .filter(s -> s.getTuaSach().daGanNhan())
                .map(s -> new UngVien(s, BookNeedMatcher.cham(nhuCau, nhan(s))))
                .filter(u -> u.ketQua().doHop() >= DO_HOP_TOI_THIEU)
                .sorted(Comparator.comparingInt((UngVien u) -> -u.ketQua().doHop())
                        .thenComparing(u -> u.sach().getGiaBan())
                        .thenComparing(u -> u.sach().getMaSach(), Comparator.reverseOrder()))
                .toList();

        Map<Integer, UngVien> theoTua = new LinkedHashMap<>();
        xepHang.forEach(u -> theoTua.putIfAbsent(u.sach().getTuaSach().getMaTuaSach(), u));
        return theoTua.values().stream().limit(SO_KET_QUA)
                .map(u -> new BookMatchResponse(BookMapper.toPublicResponse(u.sach()), u.ketQua().doHop(),
                        BookNeedMatcher.uocLuong(nhan(u.sach()), nhuCau.phutMoiNgay()), u.ketQua().hop(), u.ketQua().chuaHop()))
                .toList();
    }

    private static BookNeedMatcher.Nhan nhan(Book sach) {
        BookTitle tua = sach.getTuaSach();
        return new BookNeedMatcher.Nhan(tua.mucDichDoc(), tua.getTrinhDo(), tua.getSoTrang(), sach.getGiaBan());
    }
}
