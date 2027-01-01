package com.bookloop.repository.admin;

import com.bookloop.entity.identity.Account;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

/** Các câu đếm cho trang chủ admin, để riêng cho đỡ đụng AccountRepository */
public interface AdminDashboardRepository extends Repository<Account, Integer> {

    @Query("""
            select t.trangThai as code, count(t) as total
            from Account t
            group by t.trangThai
            """)
    List<CodeCount> countAccountsGroupedByStatus();

    @Query("""
            select t.vaiTro as code, count(t) as total
            from Account t
            group by t.vaiTro
            """)
    List<CodeCount> countAccountsGroupedByRole();

    interface CodeCount {

        String getCode();

        long getTotal();
    }
}
