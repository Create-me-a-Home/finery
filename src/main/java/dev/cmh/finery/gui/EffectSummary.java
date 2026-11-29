package dev.cmh.finery.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The effects of everything worn, added up: one total per attribute and operation, with the items behind it. Pure Java. */
public final class EffectSummary {
    /** What one worn item adds to an attribute ({@code operation}: Minecraft's attribute modifier operation id). */
    public record Contribution(String itemId, String itemName, String attribute, int operation, double value) {}

    public record Total(String attribute, int operation, double total, List<Contribution> from) {}

    private EffectSummary() {}

    /** Totals in the order their effects first appear; totals that cancel out to zero are left out. */
    public static List<Total> sum(List<Contribution> contributions) {
        Map<String, List<Contribution>> byEffect = new LinkedHashMap<>();
        for (Contribution c : contributions) {
            if (c.value() != 0) byEffect.computeIfAbsent(c.attribute() + "#" + c.operation(), k -> new ArrayList<>()).add(c);
        }
        List<Total> totals = new ArrayList<>();
        for (List<Contribution> from : byEffect.values()) {
            double total = from.stream().mapToDouble(Contribution::value).sum();
            if (Math.abs(total) > 1e-9) totals.add(new Total(from.get(0).attribute(), from.get(0).operation(), total, List.copyOf(from)));
        }
        return totals;
    }
}
