package com.bookloop.service.catalog;

import org.springframework.context.ApplicationEventPublisher;
import com.bookloop.service.notification.BusinessNotificationService;
import com.bookloop.service.management.OperationsChangedEvent;
import com.bookloop.entity.catalog.Store;
import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.dto.catalog.BookTitleRequest;
import com.bookloop.dto.catalog.BookTitleResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.catalog.UpdateCatalogStatusRequest;
import com.bookloop.entity.catalog.BookTitle;
import com.bookloop.entity.catalog.Category;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.LikePattern;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.catalog.BookTitleRepository;
import com.bookloop.repository.catalog.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookTitleManagementService {

    private final BookTitleRepository bookTitleRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final BusinessNotificationService businessNotificationService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PageResponse<BookTitleResponse> search(String tuKhoa, Integer maDM, String trangThaiBan, int page, int size) {
        checkPage(page, size);
        // Đề xuất chưa duyệt thì nằm bên trang Kiểm duyệt
        Specification<BookTitle> spec = (root, query, cb) -> cb.or(
                cb.isNull(root.get("trangThaiDuyet")),
                cb.equal(root.get("trangThaiDuyet"), ApprovalStatus.DA_DUYET.name()));
        if (maDM != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("danhMuc").get("maDM"), maDM));
        }
        if (trangThaiBan != null && !trangThaiBan.isBlank()) {
            String status = parseStatus(trangThaiBan);
            spec = spec.and((root, query, cb) -> cb.equal(root.get("trangThaiBan"), status));
        }
        if (tuKhoa != null && !tuKhoa.isBlank()) {
            String pattern = LikePattern.contains(tuKhoa);
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("tenSach")), pattern, '\\'),
                    cb.like(cb.lower(root.get("tacGia")), pattern, '\\'),
                    cb.like(cb.lower(root.get("nhaXuatBan")), pattern, '\\')));
        }
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.ASC, "tenSach").and(Sort.by(Sort.Direction.ASC, "maTuaSach")));
        return PageResponse.of(bookTitleRepository.findAll(spec, pageable).map(BookTitleResponse::from));
    }

    @Transactional(readOnly = true)
    public List<BookTitleResponse> listByCategory(Integer maDM) {
        return bookTitleRepository.findAllByDanhMuc_MaDMAndTrangThaiBanAndDanhMuc_TrangThaiBanOrderByTenSachAsc(
                maDM, SaleStatus.DANG_BAN.name(), SaleStatus.DANG_BAN.name()).stream()
                .map(BookTitleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookTitleResponse get(Integer maTuaSach) {
        return BookTitleResponse.from(find(maTuaSach));
    }

    @Transactional
    public BookTitleResponse create(BookTitleRequest request) {
        BookTitle title = BookTitle.builder().trangThaiDuyet(ApprovalStatus.DA_DUYET.name()).build();
        apply(title, request);
        return BookTitleResponse.from(bookTitleRepository.save(title));
    }

    @Transactional
    public BookTitleResponse update(Integer maTuaSach, BookTitleRequest request) {
        BookTitle title = find(maTuaSach);
        // Đổi giá bìa không làm đổi giá bán của cửa hàng nào
        apply(title, request);
        return BookTitleResponse.from(bookTitleRepository.save(title));
    }

    @Transactional
    public BookTitleResponse updateSaleStatus(Integer maTuaSach, UpdateCatalogStatusRequest request) {
        BookTitle title = find(maTuaSach);
        if (!title.daDuyet()) {
            throw new BusinessException("Tựa sách này là đề xuất chưa được duyệt");
        }
        String status = parseStatus(request.trangThaiBan());
        if (SaleStatus.DANG_BAN.name().equals(status)
                && SaleStatus.NGUNG_BAN.name().equals(title.getDanhMuc().getTrangThaiBan())) {
            throw new BusinessException("Danh mục đang ngừng bán, hãy bán lại danh mục trước");
        }
        title.setTrangThaiBan(status);
        BookTitle saved = bookTitleRepository.save(title);
        bookRepository.updateSaleStatusByTitle(maTuaSach, status);
        return BookTitleResponse.from(saved);
    }

    // Tựa do người bán đề xuất

    @Transactional
    public BookTitleResponse propose(Store cuaHang, BookTitleRequest request) {
        if (bookTitleRepository.demTrung(request.tenSach().trim(), request.tacGia().trim(),
                request.nhaXuatBan().trim(), request.namXuatBan()) > 0) {
            throw new BusinessException("Tựa sách này đã có trên sàn hoặc đang chờ duyệt. Hãy tìm lại trong danh sách.");
        }
        BookTitle title = BookTitle.builder()
                .trangThaiDuyet(ApprovalStatus.CHO_DUYET.name())
                .trangThaiBan(SaleStatus.NGUNG_BAN.name())
                .cuaHangDeXuat(cuaHang)
                .build();
        apply(title, request);
        BookTitle saved = bookTitleRepository.save(title);
        businessNotificationService.titleProposed(cuaHang, saved.getTenSach());
        return BookTitleResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BookTitleResponse> proposalsOf(Integer maCH) {
        return bookTitleRepository.findAllByCuaHangDeXuat_MaCHOrderByMaTuaSachDesc(maCH).stream()
                .map(BookTitleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<BookTitleResponse> proposals(ApprovalStatus trangThaiDuyet, Integer maDM, String tuKhoa,
                                                     int page, int size) {
        checkPage(page, size);
        Specification<BookTitle> spec = (root, query, cb) -> cb.isNotNull(root.get("cuaHangDeXuat"));
        if (trangThaiDuyet != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("trangThaiDuyet"), trangThaiDuyet.name()));
        }
        if (maDM != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("danhMuc").get("maDM"), maDM));
        }
        if (tuKhoa != null && !tuKhoa.isBlank()) {
            String pattern = LikePattern.contains(tuKhoa);
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("tenSach")), pattern, LikePattern.ESCAPE),
                    cb.like(cb.lower(root.get("tacGia")), pattern, LikePattern.ESCAPE),
                    cb.like(cb.lower(root.get("cuaHangDeXuat").get("tenCuaHang")), pattern, LikePattern.ESCAPE)));
        }
        Sort.Direction chieu = trangThaiDuyet == ApprovalStatus.CHO_DUYET ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageResponse.of(bookTitleRepository.findAll(spec, PageRequest.of(page, size, Sort.by(chieu, "maTuaSach")))
                .map(BookTitleResponse::from));
    }

    @Transactional
    public BookTitleResponse approveProposal(Integer maTuaSach) {
        BookTitle title = findPendingProposal(maTuaSach);
        if (SaleStatus.NGUNG_BAN.name().equals(title.getDanhMuc().getTrangThaiBan())) {
            throw new BusinessException("Danh mục đang ngừng bán, hãy bán lại danh mục trước");
        }
        title.setTrangThaiDuyet(ApprovalStatus.DA_DUYET.name());
        title.setTrangThaiBan(SaleStatus.DANG_BAN.name());
        title.setLyDoTuChoi(null);
        BookTitle saved = bookTitleRepository.save(title);
        businessNotificationService.titleApproved(saved.getCuaHangDeXuat(), saved.getTenSach());
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
        return BookTitleResponse.from(saved);
    }

    @Transactional
    public BookTitleResponse rejectProposal(Integer maTuaSach, String lyDo) {
        BookTitle title = findPendingProposal(maTuaSach);
        title.setTrangThaiDuyet(ApprovalStatus.TU_CHOI.name());
        title.setLyDoTuChoi(lyDo.trim());
        BookTitle saved = bookTitleRepository.save(title);
        businessNotificationService.titleRejected(saved.getCuaHangDeXuat(), saved.getTenSach(), lyDo.trim());
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
        return BookTitleResponse.from(saved);
    }

    private BookTitle findPendingProposal(Integer maTuaSach) {
        BookTitle title = find(maTuaSach);
        if (!ApprovalStatus.CHO_DUYET.name().equals(title.getTrangThaiDuyet())) {
            throw new BusinessException("Đề xuất này đã được xử lý");
        }
        return title;
    }

    private BookTitle find(Integer maTuaSach) {
        return bookTitleRepository.findById(maTuaSach)
                .orElseThrow(() -> new BusinessException("Tựa sách không tồn tại"));
    }

    private void apply(BookTitle title, BookTitleRequest request) {
        Category danhMuc = categoryRepository.findById(request.maDM())
                .orElseThrow(() -> new BusinessException("Danh mục không tồn tại"));
        boolean doiDanhMuc = title.getDanhMuc() == null
                || !title.getDanhMuc().getMaDM().equals(danhMuc.getMaDM());
        if (doiDanhMuc && SaleStatus.NGUNG_BAN.name().equals(danhMuc.getTrangThaiBan())) {
            throw new BusinessException("Danh mục đã ngừng bán, không thể thêm hoặc chuyển tựa sách vào");
        }
        title.setDanhMuc(danhMuc);
        title.setTenSach(request.tenSach().trim());
        title.setTacGia(optional(request.tacGia()));
        title.setNhaXuatBan(optional(request.nhaXuatBan()));
        title.setNamXuatBan(request.namXuatBan());
        title.setGiaGoc(request.giaGoc());
        title.setMoTaChiTiet(optional(request.moTaChiTiet()));
        title.setHinhAnhUrl(optional(request.hinhAnhUrl()));
        title.setNhanMucDich(request.mucDich().stream().distinct().sorted().map(Enum::name)
                .collect(Collectors.joining(",")));
        title.setTrinhDo(request.trinhDo());
        title.setSoTrang(request.soTrang());
    }

    private static String parseStatus(String value) {
        if (!SaleStatus.DANG_BAN.name().equals(value) && !SaleStatus.NGUNG_BAN.name().equals(value)) {
            throw new BusinessException("Trạng thái bán phải là DANG_BAN hoặc NGUNG_BAN");
        }
        return value;
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void checkPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException("Trang phải từ 0 và kích thước trang phải từ 1 đến 100");
        }
    }
}
