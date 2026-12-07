import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Phase A's point was to turn the scattered modules into one package with a
 * single way in. This is that entry point, and it closes the same seams as
 * the Python version. There is ONE validated, immutable domain model, so
 * nothing downstream invents its own shape. Money enters as BigDecimal
 * built from Strings and is converted to double ONCE, at the boundary of
 * the cash-flow engine, which is where the arithmetic lives. Results come
 * back as a named object, never a positional array, so a caller cannot
 * silently read the levered IRR where the unlevered one was meant. No
 * cross-file imports, so the IRR solver is repeated here.
 */
public class Day224UnderwritingTool {

    private static final class Lease {
        private final String tenant;
        private final BigDecimal annualRent;
        private final int voidMonths;

        Lease(String tenant, String annualRent, int voidMonths) {
            if (tenant == null || tenant.isBlank()) {
                throw new IllegalArgumentException("tenant must not be blank");
            }
            BigDecimal rent = new BigDecimal(annualRent);
            if (rent.signum() <= 0) {
                throw new IllegalArgumentException("annualRent must be positive");
            }
            if (voidMonths < 0 || voidMonths > 12) {
                throw new IllegalArgumentException("voidMonths must be between 0 and 12");
            }
            this.tenant = tenant;
            this.annualRent = rent;
            this.voidMonths = voidMonths;
        }
    }

    private static final class Deal {
        private final String name;
        private final BigDecimal price;
        private final BigDecimal purchaserCostsPct;
        private final BigDecimal opexPct;
        private final int holdYears;
        private final BigDecimal exitCapRate;
        private final BigDecimal sellingCostsPct;
        private final BigDecimal ltv;
        private final BigDecimal debtRate;
        private final int amortYears;
        private final List<Lease> leases;

        Deal(String name, String price, String purchaserCostsPct, String opexPct, int holdYears,
             String exitCapRate, String sellingCostsPct, String ltv, String debtRate,
             int amortYears, List<Lease> leases) {
            this.price = new BigDecimal(price);
            this.exitCapRate = new BigDecimal(exitCapRate);
            if (this.price.signum() <= 0) {
                throw new IllegalArgumentException("price must be positive");
            }
            if (this.exitCapRate.signum() <= 0) {
                throw new IllegalArgumentException("exitCapRate must be positive");
            }
            if (holdYears < 1 || holdYears > 30) {
                throw new IllegalArgumentException("holdYears must be between 1 and 30");
            }
            this.name = name;
            this.purchaserCostsPct = new BigDecimal(purchaserCostsPct);
            this.opexPct = new BigDecimal(opexPct);
            this.holdYears = holdYears;
            this.sellingCostsPct = new BigDecimal(sellingCostsPct);
            this.ltv = new BigDecimal(ltv);
            this.debtRate = new BigDecimal(debtRate);
            this.amortYears = amortYears;
            this.leases = List.copyOf(leases);
        }

        BigDecimal acquisitionCost() {
            return this.price.multiply(BigDecimal.ONE.add(this.purchaserCostsPct))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal passingRent() {
            BigDecimal total = BigDecimal.ZERO;
            for (Lease lease : this.leases) {
                total = total.add(lease.annualRent);
            }
            return total;
        }
    }

    private static final class Result {
        private final String dealName;
        private final double acquisitionCost;
        private final double yearOneNoi;
        private final double exitValue;
        private final double[] unleveredFlows;
        private final double[] leveredFlows;
        private final double unleveredIrr;
        private final double leveredIrr;

        Result(String dealName, double acquisitionCost, double yearOneNoi, double exitValue,
               double[] unleveredFlows, double[] leveredFlows,
               double unleveredIrr, double leveredIrr) {
            this.dealName = dealName;
            this.acquisitionCost = acquisitionCost;
            this.yearOneNoi = yearOneNoi;
            this.exitValue = exitValue;
            this.unleveredFlows = unleveredFlows;
            this.leveredFlows = leveredFlows;
            this.unleveredIrr = unleveredIrr;
            this.leveredIrr = leveredIrr;
        }

        String leverageEffect() {
            if (this.leveredIrr > this.unleveredIrr) {
                return "positive";
            }
            if (this.leveredIrr < this.unleveredIrr) {
                return "negative";
            }
            return "neutral";
        }
    }

    private static double npv(double rate, double[] flows) {
        double total = 0.0;
        for (int period = 0; period < flows.length; period++) {
            total += flows[period] / Math.pow(1.0 + rate, period);
        }
        return total;
    }

    private static double irr(double[] flows, double low, double high) {
        if (npv(low, flows) * npv(high, flows) > 0.0) {
            throw new IllegalArgumentException("the rate bracket does not contain a sign change");
        }
        for (int step = 0; step < 200; step++) {
            double mid = (low + high) / 2.0;
            if (npv(mid, flows) > 0.0) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return (low + high) / 2.0;
    }

    private static double monthlyPayment(double principal, double annualRate, int years) {
        int n = years * 12;
        if (annualRate == 0.0) {
            return principal / n;
        }
        double monthlyRate = annualRate / 12.0;
        return principal * monthlyRate / (1.0 - Math.pow(1.0 + monthlyRate, -n));
    }

    private static double loanBalance(double principal, double annualRate, int years, int monthsPaid) {
        if (annualRate == 0.0) {
            return principal * (1.0 - (double) monthsPaid / (years * 12));
        }
        double monthlyRate = annualRate / 12.0;
        double growth = Math.pow(1.0 + monthlyRate, monthsPaid);
        return principal * growth
                - monthlyPayment(principal, annualRate, years) * (growth - 1.0) / monthlyRate;
    }

    private static double stabilisedNoi(Deal deal) {
        return deal.passingRent().doubleValue() * (1.0 - deal.opexPct.doubleValue());
    }

    private static double yearOneNoi(Deal deal) {
        double collected = 0.0;
        for (Lease lease : deal.leases) {
            collected += lease.annualRent.doubleValue() * (12 - lease.voidMonths) / 12.0;
        }
        return collected * (1.0 - deal.opexPct.doubleValue());
    }

    private static double exitValue(Deal deal) {
        return stabilisedNoi(deal) / deal.exitCapRate.doubleValue()
                * (1.0 - deal.sellingCostsPct.doubleValue());
    }

    private static double[] buildUnleveredFlows(Deal deal) {
        List<Double> flows = new ArrayList<>();
        flows.add(-deal.acquisitionCost().doubleValue());
        flows.add(yearOneNoi(deal));
        for (int year = 2; year <= deal.holdYears; year++) {
            flows.add(stabilisedNoi(deal));
        }
        flows.set(flows.size() - 1, flows.get(flows.size() - 1) + exitValue(deal));
        double[] out = new double[flows.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = flows.get(i);
        }
        return out;
    }

    private static double[] buildLeveredFlows(Deal deal, double[] unlevered) {
        double loan = deal.price.doubleValue() * deal.ltv.doubleValue();
        double[] flows = Arrays.copyOf(unlevered, unlevered.length);
        if (loan == 0.0) {
            return flows;
        }
        double service = monthlyPayment(loan, deal.debtRate.doubleValue(), deal.amortYears) * 12;
        flows[0] += loan;
        for (int year = 1; year <= deal.holdYears; year++) {
            flows[year] -= service;
        }
        flows[flows.length - 1] -= loanBalance(loan, deal.debtRate.doubleValue(),
                deal.amortYears, deal.holdYears * 12);
        return flows;
    }

    private static Result underwrite(Deal deal) {
        double[] unlevered = buildUnleveredFlows(deal);
        double[] levered = buildLeveredFlows(deal, unlevered);
        return new Result(deal.name, deal.acquisitionCost().doubleValue(), yearOneNoi(deal),
                exitValue(deal), unlevered, levered,
                irr(unlevered, -0.9, 2.0), irr(levered, -0.9, 2.0));
    }

    public static void main(String[] args) {
        Deal deal = new Deal("Riverside Estate", "8000000", "0.068", "0.10", 5,
                "0.060", "0.015", "0.55", "0.055", 25,
                List.of(
                        new Lease("Acme Logistics", "250000", 0),
                        new Lease("Beta Retail", "180000", 3),
                        new Lease("Gamma Office", "120000", 6)));

        Result result = underwrite(deal);
        System.out.println(result.dealName);
        System.out.printf("  acquisition cost  GBP %,12.0f%n", result.acquisitionCost);
        System.out.printf("  passing rent      GBP %,12.0f%n", deal.passingRent().doubleValue());
        System.out.printf("  year 1 NOI        GBP %,12.0f%n", result.yearOneNoi);
        System.out.printf("  exit value        GBP %,12.0f%n", result.exitValue);
        System.out.printf("  unlevered IRR     %15.2f%%%n", result.unleveredIrr * 100);
        System.out.printf("  levered IRR       %15.2f%%%n", result.leveredIrr * 100);
        System.out.printf("  leverage          %15s%n", result.leverageEffect());

        long[] unroundedU = new long[result.unleveredFlows.length];
        long[] unroundedL = new long[result.leveredFlows.length];
        for (int i = 0; i < unroundedU.length; i++) {
            unroundedU[i] = Math.round(result.unleveredFlows[i]);
            unroundedL[i] = Math.round(result.leveredFlows[i]);
        }
        System.out.println("  unlevered flows   " + Arrays.toString(unroundedU));
        System.out.println("  levered flows     " + Arrays.toString(unroundedL));

        try {
            new Lease("Acme", "0", 0);
        } catch (IllegalArgumentException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}