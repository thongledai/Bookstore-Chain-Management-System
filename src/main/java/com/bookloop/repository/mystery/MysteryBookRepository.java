package com.bookloop.repository.mystery;

import com.bookloop.entity.mystery.MysteryBook;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MysteryBookRepository extends JpaRepository<MysteryBook, Integer> {
}
