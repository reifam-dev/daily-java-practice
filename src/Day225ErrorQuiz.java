import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Day225ErrorQuiz {

    private static final int HTTP_OK = 200;
    private static final int HTTP_UNPROCESSABLE = 422;

    private static final class FieldError {
        private final String field;
        private final String message;

        FieldError(String field, String message) {
            this.field = field;
            this.message = message
        }

        @Override
        public String toString() {
            return this.field + ": " + this.message;
        }
    }

    private static final class Response {
        private final int status;
        private final List<FieldError> errors;

        Response(int status, List<FieldError> errors) {
            this.status = status;
            this.errors = errors;
        }
    }

    private static List<FieldError> validate(Map<String, String> body) {
        List<FieldError> errors = new ArrayList<>();

        String name = body.get("name");
        if (name == null || name.isBlank()) {
            errors.add(new FieldError("name", "must not be blank"));
            return errors;
        }
        String price = body.get("price");
        if (price == null || new BigDecimal(price).signum() <= 0) {
            errors.add(new FieldError("price", "must be greater than 0"));
        }
        String capRate = body.get("exit_cap_rate");
        if (capRate == null || new BigDecimal(capRate).signum() <= 0) {
            errors.add(new FieldError("exit_cap_rate", "must be greater than 0"));
        }
        return errors;
    }

    private static Response underwrite(Map<String, String> body) {
        List<FieldError> errors = validate(body);
        return new Response(HTTP_OK, errors);
    }

    public static void main(String[] args) {
        Map<String, String> good = new LinkedHashMap<>();
        good.put("name", "Riverside Estate");
        good.put("price", "8000000");
        good.put("exit_cap_rate", "0.06");

        Response ok = underwrite(good);
        System.out.println("valid   -> " + ok.status + ", " + ok.errors.size() + " errors");

        Map<String, String> bad = new LinkedHashMap<>(good);
        bad.put("name", "");
        bad.put("price", "-1");
        bad.put("exit_cap_rate", "0");
        Response rejected = underwrite(bad);
        System.out.println("invalid -> " + rejected.status);
        System.out.println("errors  -> " + rejected.errors.size() + " " + rejected.errors);
    }
}