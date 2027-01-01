package com.bookloop.constant.membership;

public enum BirthdayGift {
    BOOKMARK("Bookmark"),
    TUI_MU("Túi mù sách");

    private final String nhan;

    BirthdayGift(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
