package com.hiking.gymsaas.card.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** §7.3 购卡、§7.7 取消未付款、§7.9 提交退卡申请。 */
public final class CardRequests {
    private CardRequests() { }

    public record Purchase(@NotBlank @Pattern(regexp = "^[1-9][0-9]{0,18}$") String productId) { }

    public record Cancellation(@NotBlank @Size(min = 1, max = 500) String reason) { }

    public record Refund(@NotBlank @Size(min = 1, max = 500) String reason) { }
}
