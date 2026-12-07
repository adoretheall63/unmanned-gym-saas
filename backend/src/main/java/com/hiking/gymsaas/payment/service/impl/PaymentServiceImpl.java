package com.hiking.gymsaas.payment.service.impl;

import com.hiking.gymsaas.booking.service.OrderRules;
import com.hiking.gymsaas.common.exception.BusinessException;
import com.hiking.gymsaas.common.exception.ErrorCode;
import com.hiking.gymsaas.payment.mapper.PaymentMapper;
import com.hiking.gymsaas.payment.model.entity.PaymentRecord;
import com.hiking.gymsaas.payment.service.PaymentRules;
import com.hiking.gymsaas.payment.service.PaymentService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 模拟支付流水（Q036/Q074）：渠道固定 MOCK，金额由订单/退款规则决定。
 *
 * <p>收费 businessKey = ORDER_FEE:{orderId}，退款 businessKey = ORDER_REFUND:{orderId}:{paymentNo}；
 * (merchant_id, business_key) 唯一键保证同一动作不重复记账；退款先锁原成功收款再计算剩余可退。
 */
@Service
@Profile("!bootstrap")
public class PaymentServiceImpl implements PaymentService {
    private final PaymentMapper mapper;

    public PaymentServiceImpl(PaymentMapper mapper) { this.mapper = mapper; }

    @Override
    public PaymentRecord recordOrderFee(long merchantId, long userId, long orderId, long amountCent,String channel) {
        if (amountCent <= 0) return null;
        String businessKey = "ORDER_FEE:" + orderId;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        try {
            mapper.insertReceipt(channel,merchantId, userId, OrderRules.paymentNo(now), orderId, businessKey, amountCent, now);
        } catch (DuplicateKeyException ex) {
            // 并发/重放：同一收费项已成功，读取原流水
            return mapper.byBusinessKey(merchantId, businessKey);
        }
        var receipt = mapper.byBusinessKey(merchantId, businessKey);
        postWallet(receipt, -amountCent);
        return receipt;
    }

    @Override
    public PaymentRecord orderReceipt(long orderId) { return mapper.orderReceipt(orderId); }

    private void postWallet(PaymentRecord payment,long delta) {
        if (!"WALLET".equals(payment.getChannel())) return;
        if (mapper.changeBalance(payment.getUserId(),delta)!=1) {
            throw new BusinessException(delta<0 ? ErrorCode.WALLET_INSUFFICIENT_BALANCE : ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
        if (mapper.postLedger(payment.getId(),delta)!=1) throw new IllegalStateException("Missing wallet posting");
    }

    @Override
    public boolean planBaseRefunds(long merchant,long user,long visit,java.util.Map<Long,Long> refunds,java.util.Map<Long,Long> prepaid) {
        var allocations = new java.util.LinkedHashMap<PaymentRecord,Long>();
        for (var entry : refunds.entrySet()) {
            long order=entry.getKey();
            long outstanding=entry.getValue();
            var receipts=mapper.receipts(merchant,user,order);
            if (receipts.stream().mapToLong(PaymentRecord::getAmountCent).sum()!=prepaid.get(order)) return false;
            for (var receipt : receipts) {
                long remaining=receipt.getAmountCent()-mapper.refunds(receipt.getId()).stream().mapToLong(Long::longValue).sum();
                if (remaining<0) return false;
                long share=Math.min(remaining,outstanding);
                if (share>0) allocations.put(receipt,share);
                outstanding-=share;
            }
            if (outstanding!=0) return false;
        }
        var now=LocalDateTime.now(ZoneOffset.UTC);
        for (var entry : allocations.entrySet()) {
            var receipt=entry.getKey();
            long amount=entry.getValue();
            String key="BASE_MINUTE_REFUND:"+visit+":"+receipt.getOrderId()+":"+receipt.getId();
            mapper.insertRefund(receipt.getChannel(),merchant,user,OrderRules.paymentNo(now),receipt.getOrderId(),
                    receipt.getId(),key,amount,now);
            postWallet(mapper.byBusinessKey(merchant,key),amount);
        }
        return true;
    }

    @Override
    public RefundResult refundOrderFee(long merchantId, long userId, long orderId, long amountCent) {
        // 锁原成功收款，串行计算已退 + 在途退款，避免并发超退
        PaymentRecord receipt = mapper.lockReceipt(orderId, merchantId, userId);
        if (receipt == null) throw new BusinessException(ErrorCode.STATE_CONFLICT);
        long refunded = mapper.refundedCent(orderId, merchantId, userId);
        long remaining = PaymentRules.remainingRefundable(receipt.getAmountCent(), refunded);
        if (!PaymentRules.validRefund(amountCent, remaining)) {
            throw new BusinessException(ErrorCode.REFUND_EXCEEDS_PAID);
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String paymentNo = OrderRules.paymentNo(now);
        String businessKey = "ORDER_REFUND:" + orderId + ":" + paymentNo;
        mapper.insertRefund(receipt.getChannel(),merchantId, userId, paymentNo, orderId, receipt.getId(), businessKey, amountCent, now);
        var refund=mapper.byBusinessKey(merchantId,businessKey);
        postWallet(refund,amountCent);
        return new RefundResult(refund, remaining - amountCent);
    }

    @Override
    public RefundResult refundOrderFeeOnce(long merchantId, long userId, long orderId, long amountCent) {
        PaymentRecord receipt = mapper.lockReceipt(orderId, merchantId, userId);
        if (receipt == null) throw new BusinessException(ErrorCode.STATE_CONFLICT);
        long refunded = mapper.refundedCent(orderId, merchantId, userId);
        long remaining = PaymentRules.remainingRefundable(receipt.getAmountCent(), refunded);
        String businessKey = "ORDER_REFUND_ONCE:" + orderId;
        PaymentRecord existing = mapper.byBusinessKey(merchantId, businessKey);
        if (existing != null) return new RefundResult(existing, remaining);
        long amount = Math.min(amountCent, remaining);
        if (amount <= 0) return new RefundResult(null, remaining);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        mapper.insertRefund(receipt.getChannel(),merchantId, userId, OrderRules.paymentNo(now), orderId, receipt.getId(),
                businessKey, amount, now);
        var refund=mapper.byBusinessKey(merchantId,businessKey);
        postWallet(refund,amount);
        return new RefundResult(refund, remaining - amount);
    }
}
