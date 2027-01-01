package com.bookloop.repository.game;

import com.bookloop.entity.game.GameBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface GameBookRepository extends JpaRepository<GameBook, Integer> {

    List<GameBook> findAllByBang_MaBangOrderByMaSBAsc(Integer maBang);

    @Query("select b.chiTiet.maCTDH from GameBook b where b.bang.nguoiChoi.maND = :maND")
    Set<Integer> findOrderItemIds(@Param("maND") Integer maND);

    @Query("""
            select distinct b.bang.maBang from GameBook b
            where b.bang.nguoiChoi.maND = :maND
              and b.trangThai <> com.bookloop.constant.game.GameBookStatus.DA_THU_HOI
              and b.chiTiet.donHangCuaHang.trangThaiDonHang = 'DA_HOAN_TRA'
            order by b.bang.maBang
            """)
    List<Integer> findBoardIdsWithReturns(@Param("maND") Integer maND);

    @Query("""
            select b from GameBook b
            where b.bang.maBang = :maBang
              and b.trangThai <> com.bookloop.constant.game.GameBookStatus.DA_THU_HOI
              and b.chiTiet.donHangCuaHang.trangThaiDonHang = 'DA_HOAN_TRA'
            """)
    List<GameBook> findReturned(@Param("maBang") Integer maBang);
}
