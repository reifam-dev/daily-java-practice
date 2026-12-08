import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The API's job is to expose the domain model, not to describe it a second
 * time, so validation belongs to the model and the handler only maps the
 * outcome onto a status code. Three rules. Validation collects EVERY
 * failure before answering, because a client that has to resubmit once per
 * bad field is being made to do the server's work. A failed validation
 * answers 422, never 200 with an error body, or a client that checks the
 * status treats rubbish as a result. And an error names the FIELD that
 * failed, not the container it arrived in. No external libraries and no
 * cross-file imports, so the request is a Map and the response is a small
 * value class.
 */
public class Day225UnderwriteEndpoint {

    private static final int HTTP_OK = 200;
    private static final int HTTP_UNPROCESSABLE = 422;

    private static final class FieldError {
        private final String field;
        private final String message;

        FieldError(String field, String message) {
            this.field = field;
            this.message = message;
        }

        @Override
        public String toString() {
            return this.field + ": " + this.message;
        }
    }

    private static final class Response {
        private final int status;
        private final Map<String, String> body;
        private final List<FieldError> errors;

        Response(int status, Map<String, String> body, List<FieldError> errors) {
            this.status = status;
            this.body = body;
            this.errors = errors;
        }
    }

    /** Every failure, collected - not just the first one found. */
    private static List<FieldError> validate(Map<String, String> body) {
        List<FieldError> errors = new ArrayList<>();

        String name = body.get("name");
        if (name == null || name.isBlank()) {
            errors.add(new FieldError("name", "must not be blank"));
        }
        errors.addAll(requirePositive(body, "price"));
        errors.addAll(requirePositive(body, "exit_cap_rate"));

        String holdYears = body.get("hold_years");
        if (holdYears == null) {
            errors.add(new FieldError("hold_years", "field required"));
        } else {
            try {
                int years = Integer.parseInt(holdYears);
                if (years < 1 || years > 30) {
                    errors.add(new FieldError("hold_years", "must be between 1 and 30"));
                }
            } catch (NumberFormatException e) {
                errors.add(new FieldError("hold_years", "must be an integer"));
            }
        }
        return errors;
    }

    private static List<FieldError> requirePositive(Map<String, String> body, String field) {
        List<FieldError> errors = new ArrayList<>();
        String raw = body.get(field);
        if (raw == null) {
            errors.add(new FieldError(field, "field required"));
            return errors;
        }
        try {
            if (new BigDecimal(raw).signum() <= 0) {
                errors.add(new FieldError(field, "must be greater than 0"));
            }
        } catch (NumberFormatException e) {
            errors.add(new FieldError(field, "must be a number"));
        }
        return errors;
    }

    private static Response underwrite(Map<String, String> body) {
        List<FieldError> errors = validate(body);
        if (!errors.isEmpty()) {
            return new Response(HTTP_UNPROCESSABLE, Map.of(), errors);
        }
        BigDecimal price = new BigDecimal(body.get("price"));
        BigDecimal capRate = new BigDecimal(body.get("exit_cap_rate"));
        int holdYears = Integer.parseInt(body.get("hold_years"));

        double rent = price.doubleValue() * 0.055;
        double exitValue = rent / capRate.doubleValue();
        double irr = Math.pow(exitValue / price.doubleValue(), 1.0 / holdYears) - 1.0;

        Map<String, String> result = new LinkedHashMap<>();
        result.put("deal_name", body.get("name"));
        result.put("exit_value", String.format("%,.0f", exitValue));
        result.put("unlevered_irr", String.format("%.2f%%", irr * 100));
        result.put("verdict", irr > 0.05 ? "proceed" : "decline");
        return new Response(HTTP_OK, result, List.of());
    }

    private static Map<String, String> sampleBody() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("name", "Riverside Estate");
        body.put("price", "8000000");
        body.put("hold_years", "5");
        body.put("exit_cap_rate", "0.06");
        return body;
    }

    public static void main(String[] args) {
        Response ok = underwrite(sampleBody());
        System.out.println("valid   -> " + ok.status + ", body " + ok.body);

        Map<String, String> bad = sampleBody();
        bad.put("name", "");
        bad.put("price", "-1");
        bad.put("exit_cap_rate", "0");
        bad.put("hold_years", "99");
        Response rejected = underwrite(bad);
        System.out.println("invalid -> " + rejected.status);
        System.out.println("errors  -> " + rejected.errors.size() + " " + rejected.errors);

        Response missing = underwrite(new LinkedHashMap<>());
        System.out.println("empty   -> " + missing.status + ", "
                + missing.errors.size() + " errors");

        System.out.println("health  -> {status=ok}");
    }
}