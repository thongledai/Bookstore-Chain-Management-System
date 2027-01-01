package com.bookloop.constant.game;

public enum TaskLevel {
    DE("Dễ", 12),
    VUA("Vừa", 9),
    KHO("Khó", 4);

    private final String nhan;
    private final int soO;

    TaskLevel(String nhan, int soO) {
        this.nhan = nhan;
        this.soO = soO;
    }

    public String getNhan() {
        return nhan;
    }

    public int getSoO() {
        return soO;
    }
}
