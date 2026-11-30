package com.krishimitra.service;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.entity.MarketPrice;
import com.krishimitra.integration.AgmarknetClient;
import com.krishimitra.integration.AgmarknetClient.Row;
import com.krishimitra.repository.MarketPriceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Mandi prices from AGMARKNET (data.gov.in). Falls back to cached rows, then to a clearly-labelled SIMULATED mock. */
@Service
@Slf4j
public class MarketService {
    public record MarketReport(String commodity, List<Row> rows, String source, boolean simulated, boolean cached,
                               String fetchedAt, String note) {}

    public static final String SIM_SOURCE = "SIMULATED DEMO DATA (not real market prices)";
    private final AgmarknetClient client;
    private final MarketPriceRepository repo;
    private final boolean allowMock;

    public MarketService(AgmarknetClient client, MarketPriceRepository repo, @Value("${krishi.market.allow-mock:true}") boolean allowMock) {
        this.client = client; this.repo = repo; this.allowMock = allowMock;
    }

    /** Prices for one crop, preferring the farmer's state; widens to all-India if the state has no rows. */
    public MarketReport prices(String crop, String state, String district) {
        String code = Glossary.canonicalCrop(crop);
        String name = Glossary.agmarknetName(code != null ? code : crop);
        String shown = code != null ? Glossary.display(code) : crop;
        try {
            List<Row> rows = client.fetch(name, state, district, 50);
            String note = null;
            if (rows.isEmpty() && district != null && !district.isBlank()) { rows = client.fetch(name, state, null, 50); note = "No rows for the district; showing the state."; }
            if (rows.isEmpty() && state != null && !state.isBlank()) { rows = client.fetch(name, null, null, 50); note = "No rows for the state; showing other states."; }
            if (rows.isEmpty()) throw new ExternalServiceException("AGMARKNET", "No recent market price reports were found for " + shown + ".");
            persist(shown, rows);
            return new MarketReport(shown, sorted(rows), "AGMARKNET via data.gov.in", false, false, Instant.now().toString(), note);
        } catch (ExternalServiceException e) {
            return fallback(shown, e);
        }
    }

    /** Same crop across many markets / states for price comparison. */
    public MarketReport compare(String crop) {
        String code = Glossary.canonicalCrop(crop);
        String shown = code != null ? Glossary.display(code) : crop;
        try {
            List<Row> rows = client.fetch(Glossary.agmarknetName(code != null ? code : crop), null, null, 100);
            if (rows.isEmpty()) throw new ExternalServiceException("AGMARKNET", "No market price reports were found for " + shown + ".");
            return new MarketReport(shown, sorted(rows), "AGMARKNET via data.gov.in", false, false, Instant.now().toString(), null);
        } catch (ExternalServiceException e) {
            return fallback(shown, e);
        }
    }

    private MarketReport fallback(String shown, ExternalServiceException cause) {
        List<MarketPrice> cached = repo.findTop30ByCommodityIgnoreCaseOrderByCreatedAtDesc(shown);
        if (!cached.isEmpty()) {
            List<Row> rows = cached.stream().map(p -> new Row(p.getState(), p.getDistrict(), p.getMarket(), p.getCommodity(), p.getVariety(),
                    p.getReportedDate(), p.getMinPrice(), p.getMaxPrice(), p.getModalPrice())).toList();
            return new MarketReport(shown, sorted(rows), "AGMARKNET via data.gov.in (saved copy)", false, true, cached.get(0).getCreatedAt().toString(),
                    "Live market service unavailable (" + cause.getMessage() + ") — showing the last saved reports with their original dates.");
        }
        if (!allowMock) throw cause;
        return mock(shown, cause.getMessage());
    }

    private MarketReport mock(String crop, String reason) {
        double base = switch (crop.toLowerCase()) { case "cotton" -> 7000; case "paddy" -> 2200; case "tomato" -> 1800;
            case "chilli" -> 15000; case "maize" -> 2100; default -> 3000; };
        String[][] mk = {{"Guntur", "Andhra Pradesh"}, {"Warangal", "Telangana"}, {"Adilabad", "Telangana"}, {"Khammam", "Telangana"}};
        double[] off = {0.02, -0.03, 0.0, -0.01};
        List<Row> rows = new java.util.ArrayList<>();
        for (int i = 0; i < mk.length; i++) {
            double modal = Math.round(base * (1 + off[i]));
            rows.add(new Row(mk[i][1], mk[i][0], mk[i][0], crop, "SIMULATED", "SIMULATED", modal * 0.95, modal * 1.05, modal));
        }
        return new MarketReport(crop, rows, SIM_SOURCE, true, false, Instant.now().toString(),
                "Real market data is unavailable (" + reason + "). These numbers are made up for demonstration only.");
    }

    private static List<Row> sorted(List<Row> rows) {
        return rows.stream().sorted(Comparator.comparing((Row r) -> sortableDate(r.reportedDate())).reversed()
                .thenComparing(Comparator.comparing((Row r) -> r.modal() == null ? 0 : r.modal()).reversed())).collect(Collectors.toList());
    }
    /** dd/MM/yyyy -> yyyyMMdd so string comparison orders by date. */
    static String sortableDate(String d) {
        if (d == null) return "";
        String[] p = d.split("/");
        return p.length == 3 ? p[2] + p[1] + p[0] : d;
    }

    private void persist(String commodity, List<Row> rows) {
        try {
            for (Row r : rows) {
                if (r.market().isBlank() || r.reportedDate().isBlank() || repo.existsByCommodityAndMarketAndReportedDate(commodity, r.market(), r.reportedDate())) continue;
                MarketPrice p = new MarketPrice();
                p.setCommodity(commodity); p.setVariety(r.variety()); p.setMarket(r.market()); p.setDistrict(r.district());
                p.setState(r.state()); p.setMinPrice(r.min()); p.setMaxPrice(r.max()); p.setModalPrice(r.modal());
                p.setReportedDate(r.reportedDate()); p.setSource("AGMARKNET via data.gov.in");
                repo.save(p);
            }
        } catch (Exception e) { log.debug("Could not cache prices: {}", e.getMessage()); }
    }
}
