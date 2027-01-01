package com.bookloop.service.game;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

public class PurchaseHistory {

    private final List<PurchaseLine> lines;

    public PurchaseHistory(List<PurchaseLine> lines) {
        this.lines = List.copyOf(lines);
    }

    public List<PurchaseLine> lines() {
        return lines;
    }

    public PurchaseContext luc(PurchaseLine line) {
        LocalDateTime dauMua = BingoBoardRules.seasonStart(line.ngayDat());
        List<BookFacts> truoc = lines.stream()
                .filter(l -> !l.maDHCH().equals(line.maDHCH()))
                .filter(l -> !l.ngayDat().isBefore(dauMua) && l.ngayDat().isBefore(line.ngayDat()))
                .filter(l -> l.conHieuLucTai(line.ngayDat()))
                .map(PurchaseLine::sach)
                .toList();
        int soTua = (int) lines.stream()
                .filter(l -> l.maDHCH().equals(line.maDHCH()))
                .map(l -> l.sach().maTuaSach())
                .distinct()
                .count();
        return context(line.sach(), truoc, soTua);
    }

    public Map<BookFacts, PurchaseContext> neuMuaBayGio(List<BookFacts> catalog, LocalDateTime bayGio) {
        LocalDateTime dauMua = BingoBoardRules.seasonStart(bayGio);
        List<BookFacts> daMua = lines.stream()
                .filter(l -> !l.ngayDat().isBefore(dauMua) && l.conHieuLucTai(bayGio))
                .map(PurchaseLine::sach)
                .toList();
        Set<Integer> shops = collect(daMua.stream(), BookFacts::maCH);
        Set<String> authors = collect(daMua.stream(), b -> author(b.tacGia()));
        Set<Integer> categories = collect(daMua.stream(), BookFacts::maDM);

        Map<Integer, Set<Integer>> titlesByShop = new HashMap<>();
        catalog.forEach(b -> titlesByShop.computeIfAbsent(b.maCH(), id -> new HashSet<>()).add(b.maTuaSach()));

        Map<BookFacts, PurchaseContext> result = new HashMap<>();
        for (BookFacts book : catalog) {
            result.put(book, new PurchaseContext(
                    !shops.contains(book.maCH()),
                    author(book.tacGia()) != null && !authors.contains(author(book.tacGia())),
                    !categories.contains(book.maDM()),
                    titlesByShop.get(book.maCH()).size()));
        }
        return result;
    }

    private static PurchaseContext context(BookFacts book, List<BookFacts> truoc, int soTua) {
        String author = author(book.tacGia());
        return new PurchaseContext(
                truoc.stream().noneMatch(b -> Objects.equals(b.maCH(), book.maCH())),
                author != null && truoc.stream().noneMatch(b -> author.equals(author(b.tacGia()))),
                truoc.stream().noneMatch(b -> Objects.equals(b.maDM(), book.maDM())),
                soTua);
    }

    private static <T> Set<T> collect(Stream<BookFacts> books, Function<BookFacts, T> field) {
        Set<T> values = new HashSet<>();
        books.map(field).filter(Objects::nonNull).forEach(values::add);
        return values;
    }

    private static String author(String name) {
        return name == null || name.isBlank() ? null : name.trim().toLowerCase(Locale.ROOT);
    }
}
