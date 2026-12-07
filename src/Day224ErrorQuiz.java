import java.math.BigDecimal;
import java.util.Arrays;

public class Day224ErrorQuiz {

    private static final class Deal {
        private final BigDecimal price;
        private final BigDecimal purchaserCostsPct;
        private final double opexPct;
        private final int holdYears;
        private final double passingRent;
        private final int voidMonths;

        Deal(String price, String purchaserCostsPct, double opexPct, int holdYears,
             double passingRent, int voidMonths) {
            this.price = new BigDecimal(price);
            this.purchaserCostsPct = new BigDecimal(purchaserCostsPct);
            this.opexPct = opexPct;
            this.holdYears = holdYears;
            this.passingRent = passingRent;
            this.voidMonths = voidMonths
        }

        double acquisitionCost() {
            return this.price.multiply(BigDecimal.ONE.add(this.purchaserCostsPct)).doubleValue();
        }
    }

    private static double dayZeroOutflow(Deal deal) {
        return -deal.price.doubleValue();
    }

    private static double[] noiByYear(Deal deal) {
        double stabilised = deal.passingRent * (1.0 - deal.opexPct);
        double letShare = (12.0 - deal.voidMonths) / 12.0;
        double[] noi = new double[deal.holdYears];
        for (int year = 0; year < deal.holdYears; year++) {
            noi[year] = stabilised * letShare;
        }
        return noi;
    }

    public static void main(String[] args) {
        Deal deal = new Deal("8000000", "0.068", 0.10, 5, 550_000.0, 6);

        System.out.printf("day 0 outflow: %,12.0f%n", dayZeroOutflow(deal));

        double[] noi = noiByYear(deal);
        long[] rounded = new long[noi.length];
        for (int i = 0; i < noi.length; i++) {
            rounded[i] = Math.round(noi[i]);
        }
        System.out.println("NOI by year:   " + Arrays.toString(rounded));
        System.out.printf("acquisition cost: %,12.0f%n", deal.acquisitionCost());
    }
}