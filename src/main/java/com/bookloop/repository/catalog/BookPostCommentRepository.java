package com.bookloop.repository.catalog;

import com.bookloop.entity.catalog.BookPostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookPostCommentRepository extends JpaRepository<BookPostComment, Integer> {

    @EntityGraph(attributePaths = "nguoiDung")
    Page<BookPostComment> findAllByBaiDang_MaBaiDang(Integer maBaiDang, Pageable pageable);

    /** Trả về số dòng đã xóa để hai yêu cầu xóa cùng lúc không trừ bộ đếm hai lần. */
    @Modifying(flushAutomatically = true)
    @Query("delete from BookPostComment c where c.maBinhLuan = :ma")
    int xoa(@Param("ma") Integer maBinhLuan);

    @Modifying(flushAutomatically = true)
    @Query("delete from BookPostComment c where c.baiDang.maBaiDang = :ma")
    int xoaTheoBai(@Param("ma") Integer maBaiDang);
}
