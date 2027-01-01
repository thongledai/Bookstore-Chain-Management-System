package com.bookloop.repository.catalog;

import com.bookloop.entity.catalog.BookPostLike;
import com.bookloop.entity.catalog.BookPostLikeKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface BookPostLikeRepository extends JpaRepository<BookPostLike, BookPostLikeKey> {

    @Query("select l.id.maBaiDang from BookPostLike l where l.id.maND = :maND and l.id.maBaiDang in :ids")
    List<Integer> findLikedIds(@Param("maND") Integer maND, @Param("ids") Collection<Integer> ids);

    @Modifying(flushAutomatically = true)
    @Query("delete from BookPostLike l where l.id.maND = :maND and l.id.maBaiDang = :ma")
    int boTim(@Param("maND") Integer maND, @Param("ma") Integer maBaiDang);

    @Modifying(flushAutomatically = true)
    @Query("delete from BookPostLike l where l.id.maBaiDang = :ma")
    int xoaTheoBai(@Param("ma") Integer maBaiDang);
}
