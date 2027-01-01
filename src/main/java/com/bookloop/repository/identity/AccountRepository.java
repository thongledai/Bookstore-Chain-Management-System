package com.bookloop.repository.identity;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bookloop.entity.identity.Account;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    List<Account> findByNguoiDung_MaND(Integer maND);

    Optional<Account> findByNguoiDung_MaNDAndVaiTro(
            Integer maND,
            String vaiTro
    );

    boolean existsByNguoiDung_MaNDAndVaiTro(
            Integer maND,
            String vaiTro
    );

    boolean existsByNguoiDung_MaNDAndVaiTroAndMaTKNot(
            Integer maND,
            String vaiTro,
            Integer maTK
    );

    List<Account> findAllByDonViVanChuyen_MaDVVCOrderByMaTKAsc(Integer maDVVC);

    /** Mã hãng mà một tài khoản vận chuyển đang hoạt động được phép thao tác. */
    @Query("""
            select d.maCode from Account t join t.donViVanChuyen d
            where t.maTK = :maTK and t.vaiTro = 'DON_VI_VAN_CHUYEN' and t.trangThai = 'HOAT_DONG'
            """)
    Optional<String> findMaCodeVanChuyen(@Param("maTK") Integer maTK);

    List<Account> findByNguoiDung_MaNDAndTrangThai(
            Integer maND,
            String trangThai
    );
}