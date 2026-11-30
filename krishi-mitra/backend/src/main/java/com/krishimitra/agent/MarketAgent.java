package com.krishimitra.agent;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.dto.Dtos.SourceRef;
import com.krishimitra.service.MarketService;
import com.krishimitra.service.MarketService.MarketReport;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** Market Intelligence Agent: mandi prices with reporting dates; never presents old data as today's price. */
@Component
public class MarketAgent implements Agent {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final MarketService market;

    public MarketAgent(MarketService market) { this.market = market; }

    @Override public AgentName name() { return AgentName.MARKET_AGENT; }

    @Override
    public AgentResult execute(AgentContext ctx) {
        Analysis a = ctx.analysis();
        String crop = a.commodity() != null ? a.commodity() : a.crop();
        if (crop == null) return AgentResult.needsInfo(name(), "Which crop's market price would you like to know?");
        try {
            MarketReport r = market.prices(crop, ctx.state(), ctx.district());
            if (r.rows().isEmpty()) return AgentResult.unavailable(name(), "No price reports were found for " + crop + ".");
            StringBuilder s = new StringBuilder();
            s.append(r.commodity()).append(" mandi prices in Rs per quintal, source: ").append(r.source());
            String latest = r.rows().get(0).reportedDate();
            if (r.simulated()) s.append(". THESE ARE SIMULATED DEMO NUMBERS, NOT REAL PRICES");
            else s.append(". Latest report date: ").append(latest).append(ageNote(latest));
            if (r.cached()) s.append(" (saved copy; live service unavailable)");
            s.append(". ");
            r.rows().stream().limit(5).forEach(row -> s.append(row.market()).append(" (").append(row.district()).append(", ").append(row.state())
                    .append(", reported ").append(row.reportedDate()).append("): min ").append(fmt(row.min())).append(", max ").append(fmt(row.max()))
                    .append(", modal ").append(fmt(row.modal())).append("; "));
            if (r.note() != null) s.append(r.note());
            return AgentResult.ok(name(), s.toString().trim(), List.of(new SourceRef("Daily market prices", r.source(), "AGMARKNET", "https://agmarknet.gov.in")),
                    r.simulated() ? "SIMULATED" : latest, r.simulated(), r.cached(), "");
        } catch (ExternalServiceException e) {
            return AgentResult.unavailable(name(), e.getMessage());
        }
    }

    private static String fmt(Double d) { return d == null ? "n/a" : String.format(Locale.ROOT, "%.0f", d); }

    private static String ageNote(String date) {
        try {
            long days = ChronoUnit.DAYS.between(LocalDate.parse(date, FMT), LocalDate.now());
            return days <= 0 ? " (today)" : days == 1 ? " (1 day old)" : " (" + days + " days old, not today's price)";
        } catch (Exception e) { return ""; }
    }
}
