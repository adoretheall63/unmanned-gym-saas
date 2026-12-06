package com.hiking.gymsaas.payment.service.impl;

import com.hiking.gymsaas.booking.service.OrderRules;
import com.hiking.gymsaas.common.exception.BusinessException;
import com.hiking.gymsaas.common.exception.ErrorCode;
import com.hiking.gymsaas.payment.mapper.PaymentMapper;
import com.hiking.gymsaas.payment.model.entity.PaymentRecord;
import com.hiking.gymsaas.payment.service.PaymentService;
import com.hiking.gymsaas.wallet.service.WalletRules;
import com.hiking.gymsaas.wallet.service.WalletService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 模拟支付流水（Q036）：渠道 MOCK 或钱包 WALLET，金额由订单决定；
 * businessKey = ORDER_FEE:{orderId}，(merchant_id, business_key) 唯一键保证换 HTTP 请求键也不会重复收费。
 */
@Service
@Profile("!bootstrap")
public class PaymentServiceImpl implements PaymentService {
    private final PaymentMapper mapper;
    private final WalletService wallets;

    public PaymentServiceImpl(PaymentMapper mapper, WalletService wallets) {
        this.mapper = mapper;
        this.wallets = wallets;
    }

    @Override
    public PaymentRecord recordOrderFee(long merchantId, long userId, long orderId, long amountCent) {
        return recordOrderFee(merchantId, userId, orderId, amountCent, "MOCK");
    }

    @Override
    public PaymentRecord recordOrderFee(long merchantId, long userId, long orderId, long amountCent,
                                        String channel) {
        if (!WalletRules.validPaymentChannel(channel)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        if (amountCent <= 0) return null;
        String businessKey = "ORDER_FEE:" + orderId;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        try {
            mapper.insertReceiptWithChannel(merchantId, userId, OrderRules.paymentNo(now), orderId, businessKey,
                    amountCent, channel, now);
        } catch (DuplicateKeyException ex) {
            // 并发/重放：同一收费项已成功，读取原流水（钱包扣款已随原事务完成，不重复扣）
            return mapper.byBusinessKey(merchantId, businessKey);
        }
        var receipt = mapper.byBusinessKey(merchantId, businessKey);
        if ("WALLET".equals(channel)) {
            wallets.debitForBooking(userId, orderId, amountCent, receipt.getId(), "WALLET_DEBIT:" + orderId);
        }
        return receipt;
    }

    @Override
    public PaymentRecord orderReceipt(long orderId) { return mapper.orderReceipt(orderId); }
}
