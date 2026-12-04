import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The memo is the deliverable, so rendering it must be dull and
 * predictable: ${placeholders} only, no expressions and no decisions, which
 * forces every value to be formatted BEFORE substitution. Two details bite
 * in Java. A placeholder with no value must fail loudly rather than be left
 * sitting in a document going to an investment committee. And in
 * Matcher.appendReplacement the replacement string treats $ and backslash
 * as special, so any money value has to go through
 * Matcher.quoteReplacement or "GBP $8m" silently corrupts the output.
 */
public class Day222MemoRendering {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([_a-zA-Z][_a-zA-Z0-9]*)}");

    private static final String MEMO = """
            ## Screening memo: ${deal_name}

            Price:             ${price}
            Acquisition cost:  ${acquisition_cost}
            Passing rent:      ${passing_rent}
            Net initial yield: ${net_initial_yield}
            Unlevered IRR:     ${unlevered_irr}
            Levered IRR:       ${levered_irr}
            Leverage:          ${leverage_effect}
            """;

    private static Map<String, String> toFields(String dealName, double price,
                                                double acquisitionCost, double passingRent,
                                                double netInitialYield, double unleveredIrr,
                                                double leveredIrr) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("deal_name", dealName);
        fields.put("price", String.format("GBP %,.0f", price));
        fields.put("acquisition_cost", String.format("GBP %,.0f", acquisitionCost));
        fields.put("passing_rent", String.format("GBP %,.0f", passingRent));
        fields.put("net_initial_yield", String.format("%.2f%%", netInitialYield * 100));
        fields.put("unlevered_irr", String.format("%.2f%%", unleveredIrr * 100));
        fields.put("levered_irr", String.format("%.2f%%", leveredIrr * 100));
        fields.put("leverage_effect", leveredIrr > unleveredIrr ? "positive" : "negative");
        return fields;
    }

    private static List<String> missingPlaceholders(String template, Map<String, String> fields) {
        List<String> missing = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            String key = matcher.group(1);
            if (!fields.containsKey(key) && !missing.contains(key)) {
                missing.add(key);
            }
        }
        return missing;
    }

    private static String render(String template, Map<String, String> fields) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = fields.get(key);
            if (value == null) {
                throw new IllegalArgumentException("no value for placeholder " + key);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public static void main(String[] args) {
        Map<String, String> fields = toFields("Riverside Estate", 8_000_000.0, 8_544_000.0,
                430_000.0, 0.0503, 0.0763, 0.0712);
        System.out.println(render(MEMO, fields));

        System.out.println("missing before render: " + missingPlaceholders(MEMO, fields));
        fields.remove("levered_irr");
        System.out.println("missing after removal:  " + missingPlaceholders(MEMO, fields));
        try {
            render(MEMO, fields);
        } catch (IllegalArgumentException e) {
            System.out.println("Rejected: " + e.getMessage());
        }

        Map<String, String> dollars = new LinkedHashMap<>();
        dollars.put("deal_name", "Cost is $8m per $1 of rent");
        System.out.println(render("Deal: ${deal_name}", dollars));
    }
}