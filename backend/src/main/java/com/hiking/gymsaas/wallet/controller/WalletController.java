package com.hiking.gymsaas.wallet.controller;

import com.hiking.gymsaas.common.page.PageQuery;
import com.hiking.gymsaas.common.page.PageResult;
import com.hiking.gymsaas.common.web.ApiResponse;
import com.hiking.gymsaas.wallet.model.vo.WalletViews;
import com.hiking.gymsaas.wallet.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** §20.3/§20.4 本人钱包余额与流水（响应不可缓存）。 */
@RestController
@Profile("!bootstrap")
@RequestMapping("/app/wallet")
public class WalletController {
    private final WalletService wallets;

    public WalletController(WalletService wallets) { this.wallets = wallets; }

    @GetMapping
    public ResponseEntity<ApiResponse<WalletViews.Balance>> wallet() {
        return ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(ApiResponse.ok(wallets.wallet()));
    }

    @GetMapping("/ledger")
    public ResponseEntity<ApiResponse<PageResult<WalletViews.LedgerItem>>> ledger(
            @Valid PageQuery page,
            @RequestParam(required = false) String fromAt,
            @RequestParam(required = false) String toAt) {
        return ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(ApiResponse.ok(wallets.ledger(page, fromAt, toAt)));
    }
}
