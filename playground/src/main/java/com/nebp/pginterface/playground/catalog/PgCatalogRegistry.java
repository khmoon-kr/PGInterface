package com.nebp.pginterface.playground.catalog;

import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 8개 PG 프로바이더(총 18개 Client · 94개 API) 전체 카탈로그를 제공하는 레지스트리 컴포넌트입니다.
 */
@Component
public class PgCatalogRegistry {

    private final List<PgProviderSpec> providers = List.of(
            TossAndWorldpayCatalogs.tossPayments(),
            NaverPayCatalog.naverPay(),
            PayPalCatalog.payPal(),
            TossAndWorldpayCatalogs.worldpayAccess(),
            TossAndWorldpayCatalogs.worldpayWpg(),
            CheckoutOmiseStripeCatalogs.checkoutCom(),
            CheckoutOmiseStripeCatalogs.omise(),
            CheckoutOmiseStripeCatalogs.stripe()
    );

    public List<PgProviderSpec> listProviders() {
        return providers;
    }
}


