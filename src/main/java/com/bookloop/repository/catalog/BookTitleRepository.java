package com.bookloop.repository.catalog;

import com.bookloop.entity.catalog.BookTitle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookTitleRepository extends JpaRepository<BookTitle, Integer>, JpaSpecificationExecutor<BookTitle> {
    List<BookTitle> findAllByDanhMuc_MaDMAndTrangThaiBanAndDanhMuc_TrangThaiBanOrderByTenSachAsc(
            Integer maDM, String trangThaiBan, String trangThaiDanhMuc);

    @Modifying(flushAutomatically = true)
    @Query("""
            update BookTitle t set t.trangThaiBan = :status
            where t.danhMuc.maDM = :maDM
              and (t.trangThaiDuyet is null or t.trangThaiDuyet = 'DA_DUYET')
            """)
    int updateSaleStatusByCategory(@Param("maDM") Integer maDM, @Param("status") String status);

    @EntityGraph(attributePaths = {"danhMuc", "cuaHangDeXuat"})
    List<BookTitle> findAllByTrangThaiDuyetOrderByNgayTaoAsc(String trangThaiDuyet);

    @EntityGraph(attributePaths = {"danhMuc", "cuaHangDeXuat"})
    List<BookTitle> findAllByCuaHangDeXuat_MaCHOrderByMaTuaSachDesc(Integer maCH);

    /** Trùng tên, tác giả, NXB và năm thì coi là một tựa, không tính mấy đề xuất đã bị từ chối */
    @Query("""
            select count(t) from BookTitle t
            where lower(t.tenSach) = lower(:ten) and lower(t.tacGia) = lower(:tacGia)
              and lower(t.nhaXuatBan) = lower(:nxb) and t.namXuatBan = :nam
              and (t.trangThaiDuyet is null or t.trangThaiDuyet <> 'TU_CHOI')
            """)
    long demTrung(@Param("ten") String ten, @Param("tacGia") String tacGia,
                  @Param("nxb") String nxb, @Param("nam") Integer nam);

    @Override
    @EntityGraph(attributePaths = "danhMuc")
    Page<BookTitle> findAll(Specification<BookTitle> specification, Pageable pageable);
}
