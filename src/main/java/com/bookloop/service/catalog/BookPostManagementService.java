package com.bookloop.service.catalog;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.PostType;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.dto.catalog.BookPostRequest;
import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.BookPost;
import com.bookloop.entity.catalog.Store;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookPostCommentRepository;
import com.bookloop.repository.catalog.BookPostLikeRepository;
import com.bookloop.repository.catalog.BookPostRepository;
import com.bookloop.repository.catalog.BookPostSpecifications;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.store.StoreRepository;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.catalog.ReviewMediaUploadService.UploadedMedia;
import com.bookloop.service.management.OperationsChangedEvent;
import com.bookloop.service.notification.BusinessNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Cửa hàng đăng, sửa, xóa bài của mình; quản lý duyệt hoặc gỡ bài. */
@Service
@RequiredArgsConstructor
public class BookPostManagementService {

    private static final int SO_BAI_DA_DUYET_GAN_DAY = 30;

    private final BookPostRepository postRepository;
    private final BookPostLikeRepository likeRepository;
    private final BookPostCommentRepository commentRepository;
    private final BookRepository bookRepository;
    private final StoreRepository storeRepository;
    private final StoreAccess storeAccess;
    private final ReviewMediaUploadService mediaUploadService;
    private final BusinessNotificationService businessNotificationService;
    private final ApplicationEventPublisher eventPublisher;

    // ---------------- Cửa hàng ----------------

    @Transactional(readOnly = true)
    public PageResponse<BookPostResponse> myPosts(int page, int size) {
        Store store = myStore();
        BookPostService.checkPage(page, size, 50);
        return PageResponse.of(postRepository.findAll(BookPostSpecifications.ofStore(store.getMaCH()),
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maBaiDang")))
                .map(p -> BookPostResponse.from(p, false, true)));
    }

    @Transactional
    public BookPostResponse create(BookPostRequest request) {
        Store store = myActiveStore();
        BookPost post = new BookPost();
        apply(post, request, store);
        return save(post, store);
    }

    /** Sửa nội dung thì bài quay về chờ duyệt. Không gửi video mới thì giữ video cũ. */
    @Transactional
    public BookPostResponse update(Integer maBaiDang, BookPostRequest request) {
        Store store = myActiveStore();
        BookPost post = findOwned(maBaiDang, store);
        if (post.getLoai() != request.kieu().getLoai()) {
            throw new BusinessException("Không thể đổi giữa bài video và bài Lật thử sách. Hãy đăng bài mới.");
        }
        apply(post, request, store);
        return save(post, store);
    }

    @Transactional
    public void delete(Integer maBaiDang) {
        BookPost post = findOwned(maBaiDang, myStore());
        UploadedMedia video = videoOf(post);
        likeRepository.xoaTheoBai(maBaiDang);
        commentRepository.xoaTheoBai(maBaiDang);
        postRepository.delete(post);
        cleanupAfter(video, true);
    }

    private BookPostResponse save(BookPost post, Store store) {
        post.setTrangThaiDuyet(ApprovalStatus.CHO_DUYET.name());
        post.setLyDoTuChoi(null);
        BookPost saved = postRepository.saveAndFlush(post);
        businessNotificationService.postSubmitted(store, saved.getTieuDe());
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
        return BookPostResponse.from(saved, false, true);
    }

    private void apply(BookPost post, BookPostRequest request, Store store) {
        Book book = bookRepository.findById(request.maSach())
                .orElseThrow(() -> new BusinessException("Sách không tồn tại"));
        if (!store.getMaCH().equals(book.getCuaHang().getMaCH())) {
            throw new AccessDeniedException("Bạn chỉ được đăng bài về sách của cửa hàng mình");
        }
        if (!ApprovalStatus.DA_DUYET.name().equals(book.getTrangThaiDuyet())
                || !SaleStatus.DANG_BAN.name().equals(book.getTrangThaiBan())) {
            throw new BusinessException("Chỉ đăng bài về sách đã duyệt và đang bán");
        }
        MultipartFile video = request.video() == null || request.video().isEmpty() ? null : request.video();
        boolean laVideo = request.kieu().getLoai() == PostType.VIDEO;
        if (!laVideo && video != null) {
            throw new BusinessException("Bài Lật thử sách không kèm video");
        }
        if (laVideo && video == null && post.getVideoUrl() == null) {
            throw new BusinessException("Vui lòng chọn video MP4 hoặc WebM");
        }
        post.setSach(book);
        post.setLoai(request.kieu().getLoai());
        post.setKieu(request.kieu());
        post.setTieuDe(request.tieuDe().strip());
        post.setNoiDung(request.noiDung().strip());
        if (video != null) {
            replaceVideo(post, video, store);
        }
    }

    private void replaceVideo(BookPost post, MultipartFile file, Store store) {
        String ten = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!ten.endsWith(".mp4") && !ten.endsWith(".webm")) {
            throw new BusinessException("Vui lòng chọn video MP4 hoặc WebM");
        }
        UploadedMedia cu = videoOf(post);
        UploadedMedia moi = mediaUploadService.uploadTo(List.of(file), "bookloop/posts/" + store.getMaCH()).get(0);
        cleanupAfter(moi, false);
        cleanupAfter(cu, true);
        post.setVideoUrl(moi.mediaUrl());
        post.setVideoPublicId(moi.publicId());
    }

    private static UploadedMedia videoOf(BookPost post) {
        return post.getVideoPublicId() == null ? null
                : new UploadedMedia("VIDEO", post.getVideoUrl(), post.getVideoPublicId(), "video");
    }

    /** Xóa tệp trên Cloudinary khi giao dịch kết thúc: tệp cũ khi lưu thành công, tệp mới khi lưu thất bại. */
    private void cleanupAfter(UploadedMedia media, boolean khiThanhCong) {
        if (media == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if ((status == STATUS_COMMITTED) == khiThanhCong) {
                    mediaUploadService.cleanup(List.of(media));
                }
            }
        });
    }

    private Store myStore() {
        return storeRepository.findByChuShop_MaND(storeAccess.requireOwner())
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký cửa hàng"));
    }

    private Store myActiveStore() {
        Store store = myStore();
        if (!ApprovalStatus.DA_DUYET.name().equals(store.getTrangThaiDuyet())) {
            throw new BusinessException("Cửa hàng chưa được duyệt hoặc đang bị tạm khóa, chưa thể đăng bài");
        }
        return store;
    }

    private BookPost findOwned(Integer maBaiDang, Store store) {
        BookPost post = find(maBaiDang);
        if (!store.getMaCH().equals(post.getSach().getCuaHang().getMaCH())) {
            throw new AccessDeniedException("Bạn không có quyền quản lý bài của cửa hàng khác");
        }
        return post;
    }

    // ---------------- Quản lý ----------------

    /** Bài chờ duyệt (cũ trước), sau đó là các bài đang hiển thị gần đây để gỡ khi cần. */
    @Transactional(readOnly = true)
    public List<BookPostResponse> forModeration() {
        storeAccess.requireModerator();
        var cho = postRepository.findAll(BookPostSpecifications.withStatus(ApprovalStatus.CHO_DUYET),
                PageRequest.of(0, 100, Sort.by("maBaiDang")));
        var daDuyet = postRepository.findAll(BookPostSpecifications.withStatus(ApprovalStatus.DA_DUYET),
                PageRequest.of(0, SO_BAI_DA_DUYET_GAN_DAY, Sort.by(Sort.Direction.DESC, "maBaiDang")));
        return Stream.concat(cho.stream(), daDuyet.stream())
                .map(p -> BookPostResponse.from(p, false, true)).toList();
    }

    @Transactional
    public BookPostResponse approve(Integer maBaiDang) {
        storeAccess.requireModerator();
        BookPost post = find(maBaiDang);
        if (!ApprovalStatus.CHO_DUYET.name().equals(post.getTrangThaiDuyet())) {
            throw new BusinessException("Bài này đã được xử lý");
        }
        post.setTrangThaiDuyet(ApprovalStatus.DA_DUYET.name());
        post.setLyDoTuChoi(null);
        businessNotificationService.postApproved(post.getSach().getCuaHang(), post.getTieuDe());
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
        return BookPostResponse.from(post, false, true);
    }

    /** Dùng cho cả từ chối bài chờ duyệt lẫn gỡ bài đang hiển thị. */
    @Transactional
    public BookPostResponse reject(Integer maBaiDang, String lyDo) {
        storeAccess.requireModerator();
        BookPost post = find(maBaiDang);
        if (ApprovalStatus.TU_CHOI.name().equals(post.getTrangThaiDuyet())) {
            throw new BusinessException("Bài này đã được xử lý");
        }
        post.setTrangThaiDuyet(ApprovalStatus.TU_CHOI.name());
        post.setLyDoTuChoi(lyDo.strip());
        businessNotificationService.postRejected(post.getSach().getCuaHang(), post.getTieuDe(), lyDo.strip());
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
        return BookPostResponse.from(post, false, true);
    }

    private BookPost find(Integer maBaiDang) {
        return postRepository.findById(maBaiDang)
                .orElseThrow(() -> new BusinessException("Bài đăng không tồn tại"));
    }
}
