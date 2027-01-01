package com.bookloop.repository.catalog;

import com.bookloop.entity.catalog.BookPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookPostRepository extends JpaRepository<BookPost, Integer>, JpaSpecificationExecutor<BookPost> {

    @Override
    @EntityGraph(attributePaths = {"sach", "sach.cuaHang", "sach.tuaSach"})
    Page<BookPost> findAll(Specification<BookPost> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"sach", "sach.cuaHang", "sach.tuaSach"})
    Optional<BookPost> findOne(Specification<BookPost> specification);

    @Modifying(flushAutomatically = true)
    @Query("update BookPost p set p.soTim = p.soTim + :delta where p.maBaiDang = :ma")
    int congTim(@Param("ma") Integer maBaiDang, @Param("delta") int delta);

    @Modifying(flushAutomatically = true)
    @Query("update BookPost p set p.soBinhLuan = p.soBinhLuan + :delta where p.maBaiDang = :ma")
    int congBinhLuan(@Param("ma") Integer maBaiDang, @Param("delta") int delta);

    @Query("select p.soTim from BookPost p where p.maBaiDang = :ma")
    int demTim(@Param("ma") Integer maBaiDang);
}
