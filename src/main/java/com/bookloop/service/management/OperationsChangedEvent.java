package com.bookloop.service.management;

/**
 * Có gì đó Quản lý cần thấy vừa đổi. OperationsPusher báo cho các Quản lý đang mở trang.
 *
 * @param phan phần cần tải lại: payouts, refunds, transactions, commissions, moderation
 */
public record OperationsChangedEvent(String phan) {

    public static final String PAYOUTS = "payouts";
    public static final String REFUNDS = "refunds";
    public static final String TRANSACTIONS = "transactions";
    public static final String COMMISSIONS = "commissions";
    public static final String MODERATION = "moderation";
}
