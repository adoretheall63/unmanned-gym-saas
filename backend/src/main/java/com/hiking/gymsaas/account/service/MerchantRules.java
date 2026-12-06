package com.hiking.gymsaas.account.service;

import com.hiking.gymsaas.account.model.entity.Merchant;
import com.hiking.gymsaas.common.web.ConfigurationEtags;

/** §3.1/§20.16 商家配置 ETag：可写字段为名称与状态；停用后 ETag 会变化。 */
public final class MerchantRules {
    private MerchantRules() { }

    public static String etag(Merchant merchant) {
        return etag(merchant == null ? null : merchant.getName(), merchant == null ? null : merchant.getStatus());
    }

    public static String etag(String name, String status) {
        return ConfigurationEtags.of((name == null ? "" : name) + "|" + (status == null ? "" : status));
    }
}
