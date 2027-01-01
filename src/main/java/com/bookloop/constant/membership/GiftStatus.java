package com.bookloop.constant.membership;

public enum GiftStatus {
    CHO_DIA_CHI,
    CHO_GUI,
    DANG_GUI,
    DA_GIAO,
    DA_THU_HOI;

    public boolean isNotSent() {
        return this == CHO_DIA_CHI || this == CHO_GUI;
    }
}
