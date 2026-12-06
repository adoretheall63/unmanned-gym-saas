package com.hiking.gymsaas.payment.service;

import com.hiking.gymsaas.payment.model.entity.PaymentRecord;

/** §6.4 模拟支付的现金流水写入；业务键保证同一订单不重复收费。 */
public interface PaymentService {
    /** 订单预约费收入；零元返回 null（不建现金流水）。 */
    PaymentRecord recordOrderFee(long merchantId, long userId, long orderId, long amountCent);

    /**
     * §6.4/§20.3 预约费收入并指定渠道：MOCK 为原模拟支付；WALLET 从本人钱包扣款，
     * 余额不足抛 WALLET_INSUFFICIENT_BALANCE，扣款与成功收款同事务。
     */
    PaymentRecord recordOrderFee(long merchantId, long userId, long orderId, long amountCent, String channel);

    /** 已成功的订单预约费流水，用于换键重复确认时返回原结果。 */
    PaymentRecord orderReceipt(long orderId);
}
