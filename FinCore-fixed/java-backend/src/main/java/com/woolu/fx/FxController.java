package com.woolu.fx;

import com.woolu.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Indicative exchange rates only. Buying or selling currency needs a licensed forex bureau partner,
 * so exchangeEnabled stays false until then. Rates come from configuration (woolu.fx.rates).
 */
@Tag(name = "Exchange")
@RestController
@RequestMapping("/api/v1/fx")
public class FxController {

    private final AppProperties props;

    public FxController(AppProperties props) {
        this.props = props;
    }

    public record Rate(String currency, BigDecimal gmdPerUnit) {
    }

    public record Rates(String base, boolean indicative, boolean exchangeEnabled, List<Rate> rates) {
    }

    @Operation(summary = "Indicative rates in dalasi; gmdPerUnit is null until a rate source is configured")
    @GetMapping("/rates")
    public Rates rates() {
        Set<String> currencies = new LinkedHashSet<>(List.of("USD", "EUR", "GBP"));
        currencies.addAll(props.getFx().getRates().keySet());
        List<Rate> rates = new ArrayList<>();
        for (String currency : currencies) {
            rates.add(new Rate(currency, props.getFx().getRates().get(currency)));
        }
        return new Rates("GMD", true, false, rates);
    }
}
