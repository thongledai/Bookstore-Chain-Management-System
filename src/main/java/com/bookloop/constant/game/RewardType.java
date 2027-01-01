package com.bookloop.constant.game;

public enum RewardType {
    FREESHIP("Freeship"),
    VOUCHER("Voucher giảm tiền"),
    TUI_MU("Túi mù sách");

    private final String nhan;

    RewardType(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
