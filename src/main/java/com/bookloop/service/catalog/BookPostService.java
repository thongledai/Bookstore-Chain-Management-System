package com.bookloop.service.catalog;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.catalog.PostType;
import com.bookloop.dto.catalog.BookPostCommentResponse;
import com.bookloop.dto.catalog.BookPostLikeResponse;
import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.entity.catalog.BookPost;
import com.bookloop.entity.catalog.BookPostComment;
import com.bookloop.entity.catalog.BookPostLike;
import com.bookloop.entity.catalog.BookPostLikeKey;
import com.bookloop.entity.identity.User;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.repository.catalog.BookPostCommentRepository;
import com.bookloop.repository.catalog.BookPostLikeRepository;
import com.bookloop.repository.catalog.BookPostRepository;
import com.bookloop.repository.catalog.BookPostSpecifications;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Xem bài, thả tim, bình luận. Chưa đăng nhập thì nguoiXem là null. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookPostService {

    private final BookPostRepository postRepository;
    private final BookPostLikeRepository likeRepository;
    private final BookPostCommentRepository commentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public PageResponse<BookPostResponse> list(PostType loai, Integer maSach, Integer maCH, String sort, int page,
                                               int size, AuthenticatedUserDetails nguoiXem) {
        checkPage(page, size, 30);
        var spec = BookPostSpecifications.publicVisible();
        if (loai != null) {
            spec = spec.and(BookPostSpecifications.ofType(loai));
        }
        if (maSach != null) {
            spec = spec.and(BookPostSpecifications.ofBook(maSach));
        }
        if (maCH != null) {
            spec = spec.and(BookPostSpecifications.ofStore(maCH));
        }
        Sort moiNhat = Sort.by(Sort.Direction.DESC, "maBaiDang");
        Sort order = switch (sort) {
            case "moi-nhat" -> moiNhat;
            case "noi-bat" -> Sort.by(Sort.Direction.DESC, "soTim").and(moiNhat);
            default -> throw new BusinessException("Cách sắp xếp không hợp lệ");
        };
        var result = postRepository.findAll(spec, PageRequest.of(page, size, order));
        Set<Integer> daThich = likedIds(nguoiXem, result.getContent());
        return PageResponse.of(result.map(p ->
                BookPostResponse.from(p, daThich.contains(p.getMaBaiDang()), false)));
    }

    public PageResponse<BookPostResponse> liked(PostType loai, int page, int size, AuthenticatedUserDetails nguoiXem) {
        checkPage(page, size, 30);
        return PageResponse.of(postRepository.findLiked(nguoiXem.maND(), loai, ApprovalStatus.DA_DUYET.name(),
                SaleStatus.DANG_BAN.name(), PageRequest.of(page, size)).map(p -> BookPostResponse.from(p, true, false)));
    }

    public BookPostResponse get(Integer maBaiDang, AuthenticatedUserDetails nguoiXem) {
        BookPost post = findPublic(maBaiDang);
        return BookPostResponse.from(post, !likedIds(nguoiXem, List.of(post)).isEmpty(), false);
    }

    /** Bấm tim hai lần vẫn chỉ tính một */
    @Transactional
    public BookPostLikeResponse setLike(Integer maBaiDang, boolean thich, AuthenticatedUserDetails nguoiXem) {
        BookPost post = findPublic(maBaiDang);
        // Khóa người dùng lại, lỡ bấm đúp cũng không cộng hai
        User user = entityManager.find(User.class, nguoiXem.maND(), LockModeType.PESSIMISTIC_WRITE);
        if (user == null) {
            throw new BusinessException("Người dùng không tồn tại");
        }
        var key = new BookPostLikeKey(user.getMaND(), maBaiDang);
        if (thich) {
            if (!likeRepository.existsById(key)) {
                likeRepository.saveAndFlush(BookPostLike.builder().id(key).nguoiDung(user).baiDang(post).build());
                postRepository.congTim(maBaiDang, 1);
            }
        } else if (likeRepository.boTim(user.getMaND(), maBaiDang) > 0) {
            postRepository.congTim(maBaiDang, -1);
        }
        return new BookPostLikeResponse(thich, postRepository.demTim(maBaiDang));
    }

    public PageResponse<BookPostCommentResponse> comments(Integer maBaiDang, int page, int size,
                                                          AuthenticatedUserDetails nguoiXem) {
        checkPage(page, size, 50);
        BookPost post = findPublic(maBaiDang);
        var result = commentRepository.findAllByBaiDang_MaBaiDang(maBaiDang,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maBinhLuan")));
        return PageResponse.of(result.map(c -> toResponse(c, post, nguoiXem)));
    }

    @Transactional
    public BookPostCommentResponse comment(Integer maBaiDang, String noiDung, AuthenticatedUserDetails nguoiXem) {
        BookPost post = findPublic(maBaiDang);
        User user = entityManager.find(User.class, nguoiXem.maND());
        if (user == null) {
            throw new BusinessException("Người dùng không tồn tại");
        }
        BookPostComment saved = commentRepository.saveAndFlush(BookPostComment.builder()
                .baiDang(post).nguoiDung(user).noiDung(noiDung.strip())
                .laCuaHang(laChuBai(post, nguoiXem)).build());
        postRepository.congBinhLuan(maBaiDang, 1);
        return toResponse(saved, post, nguoiXem);
    }

    @Transactional
    public void deleteComment(Integer maBinhLuan, AuthenticatedUserDetails nguoiXem) {
        BookPostComment comment = commentRepository.findById(maBinhLuan)
                .orElseThrow(() -> new BusinessException("Bình luận không tồn tại"));
        BookPost post = comment.getBaiDang();
        if (!coTheXoa(comment, post, nguoiXem)) {
            throw new AccessDeniedException("Bạn không có quyền xóa bình luận này");
        }
        if (commentRepository.xoa(maBinhLuan) > 0) {
            postRepository.congBinhLuan(post.getMaBaiDang(), -1);
        }
    }

    private BookPost findPublic(Integer maBaiDang) {
        return postRepository.findOne(BookPostSpecifications.publicVisible()
                        .and(BookPostSpecifications.hasId(maBaiDang)))
                .orElseThrow(() -> new BusinessException("Bài đăng không tồn tại hoặc không còn hiển thị"));
    }

    private Set<Integer> likedIds(AuthenticatedUserDetails nguoiXem, List<BookPost> posts) {
        if (nguoiXem == null || posts.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(likeRepository.findLikedIds(nguoiXem.maND(),
                posts.stream().map(BookPost::getMaBaiDang).toList()));
    }

    private static BookPostCommentResponse toResponse(BookPostComment c, BookPost post,
                                                      AuthenticatedUserDetails nguoiXem) {
        String hoTen = c.getNguoiDung().getHoTen();
        String ten = c.isLaCuaHang() ? post.getSach().getCuaHang().getTenCuaHang()
                : hoTen == null || hoTen.isBlank() ? "Người dùng" : hoTen;
        return new BookPostCommentResponse(c.getMaBinhLuan(), ten,
                c.isLaCuaHang() ? null : c.getNguoiDung().getAvatarUrl(), c.isLaCuaHang(), c.getNoiDung(),
                c.getNgayTao(), coTheXoa(c, post, nguoiXem));
    }

    /** Người viết, cửa hàng đăng bài và quản lý đều xóa được */
    private static boolean coTheXoa(BookPostComment c, BookPost post, AuthenticatedUserDetails nguoiXem) {
        return nguoiXem != null && (c.getNguoiDung().getMaND().equals(nguoiXem.maND())
                || laChuBai(post, nguoiXem)
                || Role.QUAN_LY.name().equals(nguoiXem.vaiTro())
                || Role.QUAN_TRI_VIEN.name().equals(nguoiXem.vaiTro()));
    }

    private static boolean laChuBai(BookPost post, AuthenticatedUserDetails nguoiXem) {
        return Role.CHU_CUA_HANG.name().equals(nguoiXem.vaiTro())
                && nguoiXem.maND().equals(post.getSach().getCuaHang().getChuShop().getMaND());
    }

    static void checkPage(int page, int size, int maxSize) {
        if (page < 0 || size < 1 || size > maxSize || (long) page * size > Integer.MAX_VALUE) {
            throw new BusinessException("Trang phải từ 0 và kích thước trang phải từ 1 đến " + maxSize);
        }
    }
}
