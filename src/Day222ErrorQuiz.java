import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Day222ErrorQuiz {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([_a-zA-Z][_a-zA-Z0-9]*)}");

    private static String render(String template, Map<String, String> fields) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = fields.get(key);
            if (value == null) {
                continue;
            }
            matcher.appendReplacement(out, value);
        }
        matcher.appendTail(out)
        return out.toString();
    }

    public static void main(String[] args) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("deal_name", "Riverside Estate");
        fields.put("levered_irr", "7.12%");

        System.out.println(render("Deal: ${deal_name}, IRR ${levered_irr}", fields));
        try {
            System.out.println(render("Deal: ${deal_name}, exit cap ${exit_cap_rate}", fields));
        } catch (IllegalArgumentException e) {
            System.out.println("Rejected: " + e.getMessage());
        }

        Map<String, String> dollars = new LinkedHashMap<>();
        dollars.put("note", "Cost is $8m per $1 of rent");
        try {
            System.out.println(render("Note: ${note}", dollars));
        } catch (RuntimeException e) {
            System.out.println("Crashed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}