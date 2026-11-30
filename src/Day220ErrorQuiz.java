import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Day220ErrorQuiz {

    private static final class Assumptions {
        private static final List<String> notes = new ArrayList<>();
        private final double exitCapRate;
        private final double rentalGrowth;
        private final int voidMonths;

        Assumptions(double exitCapRate, double rentalGrowth, int voidMonths) {
            this.exitCapRate = exitCapRate;
            this.rentalGrowth = rentalGrowth;
            this.voidMonths = voidMonths
        }

        Assumptions withExitCapRate(double value) {
            return new Assumptions(value, this.rentalGrowth, this.voidMonths);
        }

        Assumptions withRentalGrowth(double value) {
            return new Assumptions(this.exitCapRate, value, this.voidMonths);
        }

        Assumptions withVoidMonths(int value) {
            return new Assumptions(this.exitCapRate, this.rentalGrowth, value);
        }
    }

    private static final class Scenario {
        private final String name;
        private final Assumptions assumptions;

        Scenario(String name, Assumptions assumptions) {
            this.name = name;
            this.assumptions = assumptions;
        }
    }

    private static double exitValue(Assumptions a, double passingRent, int years) {
        double grown = passingRent * Math.pow(1.0 + a.rentalGrowth, years);
        int letMonths = Math.max(0, 12 - a.voidMonths);
        return grown * letMonths / 12.0 * 0.90 / a.exitCapRate;
    }

    public static void main(String[] args) {
        Assumptions base = new Assumptions(0.0600, 0.025, 3);
        Assumptions upside = base.withExitCapRate(0.0550).withRentalGrowth(0.035);
        Assumptions downside = base.withExitCapRate(0.0675).withVoidMonths(9);
        List<Scenario> scenarios = new ArrayList<>(List.of(
                new Scenario("base", base),
                new Scenario("upside", upside),
                new Scenario("downside", downside)));

        upside.notes.add("cap rate compressed");
        System.out.println("notes on base: " + base.notes);

        scenarios.sort(Comparator.comparing((Scenario s) -> s.name).reversed());
        List<String> order = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            order.add(scenario.name);
        }
        System.out.println("ranked: " + order);
        System.out.printf("upside exit value %,.0f%n", exitValue(upside, 430_000.0, 5));
    }
}