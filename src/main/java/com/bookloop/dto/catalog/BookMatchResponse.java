package com.bookloop.dto.catalog;

import java.util.List;

public record BookMatchResponse(BookResponse sach, int doHop, String thoiGianDoc, List<String> hop,
                                List<String> chuaHop) {
}
