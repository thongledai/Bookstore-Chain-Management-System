package com.bookloop.repository.catalog;

import com.bookloop.constant.catalog.PostType;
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

    @Query(value = """
            select p from BookPost p
            join BookPostLike l on l.id.maBaiDang = p.maBaiDang
            join fetch p.sach s join fetch s.cuaHang c join fetch s.tuaSach t join t.danhMuc d
            where l.id.maND = :maND and p.loai = :loai and p.trangThaiDuyet = :duyet
              and s.trangThaiDuyet = :duyet and s.trangThaiBan = :ban and c.trangThaiDuyet = :duyet
              and t.trangThaiBan = :ban and d.trangThaiBan = :ban
            order by l.ngayTao desc, p.maBaiDang desc
            """, countQuery = """
            select count(p) from BookPost p
            join BookPostLike l on l.id.maBaiDang = p.maBaiDang
            join p.sach s join s.cuaHang c join s.tuaSach t join t.danhMuc d
            where l.id.maND = :maND and p.loai = :loai and p.trangThaiDuyet = :duyet
              and s.trangThaiDuyet = :duyet and s.trangThaiBan = :ban and c.trangThaiDuyet = :duyet
              and t.trangThaiBan = :ban and d.trangThaiBan = :ban
            """)
    Page<BookPost> findLiked(@Param("maND") Integer maND, @Param("loai") PostType loai,
                             @Param("duyet") String duyet, @Param("ban") String ban, Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("update BookPost p set p.soTim = p.soTim + :delta where p.maBaiDang = :ma")
    int congTim(@Param("ma") Integer maBaiDang, @Param("delta") int delta);

    @Modifying(flushAutomatically = true)
    @Query("update BookPost p set p.soBinhLuan = p.soBinhLuan + :delta where p.maBaiDang = :ma")
    int congBinhLuan(@Param("ma") Integer maBaiDang, @Param("delta") int delta);

    @Query("select p.soTim from BookPost p where p.maBaiDang = :ma")
    int demTim(@Param("ma") Integer maBaiDang);
}
