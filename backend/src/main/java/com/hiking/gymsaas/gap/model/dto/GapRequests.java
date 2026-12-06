package com.hiking.gymsaas.gap.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** §20.9 容量模板 / §20.16 商家关停请求。 */
public final class GapRequests {
    private GapRequests() { }

    public record CapacityHour(@NotNull @Min(0) @Max(23) Integer hour,
                               @NotNull @Min(0) Integer capacity) { }

    public record CapacitySchedule(
            @NotNull @Size(max = 24) List<@Valid CapacityHour> hours,
            @NotBlank @Size(min = 1, max = 500) String reason) { }

    public record MerchantDisable(
            @NotBlank @Pattern(regexp = "^DISABLED$") String status,
            @NotBlank @Pattern(regexp = "^DISABLE_MERCHANT$") String confirmation,
            @NotBlank @Size(min = 1, max = 500) String reason) { }
}
