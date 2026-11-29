import java.util.Arrays;

/**
 * A refinance in year N is four movements, not one. The new loan is sized
 * on the asset's CURRENT value, not on what it originally cost. The old
 * loan is repaid at its OUTSTANDING balance, which an amortising loan has
 * been reducing all along. The prepayment fee is charged on that
 * outstanding balance too, never on the original principal. What reaches
 * the equity is only what is left over: new loan less old balance less fee.
 * No cross-file imports, so the loan maths is repeated here.
 */
public class Day219Refinancing {

    private static final class RefinanceTerms {
        private final double currentValue;
        private final double newLtv;
        private final double newRate;
        private final int newAmortYears;
        private final double prepaymentFeePct;

        RefinanceTerms(double currentValue, double newLtv, double newRate,
                       int newAmortYears, double prepaymentFeePct) {
            if (newLtv <= 0.0 || newLtv > 1.0) {
                throw new IllegalArgumentException("newLtv must be above 0 and at most 1");
            }
            if (prepaymentFeePct < 0.0) {
                throw new IllegalArgumentException("prepaymentFeePct cannot be negative");
            }
            this.currentValue = currentValue;
            this.newLtv = newLtv;
            this.newRate = newRate;
            this.newAmortYears = newAmortYears;
            this.prepaymentFeePct = prepaymentFeePct;
        }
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
        double payment = monthlyPayment(principal, annualRate, years);
        return principal * growth - payment * (growth - 1.0) / monthlyRate;
    }

    private static double sizeNewLoan(RefinanceTerms terms) {
        return terms.currentValue * terms.newLtv;
    }

    private static double prepaymentFee(double outstanding, double feePct) {
        return outstanding * feePct;
    }

    public static void main(String[] args) {
        RefinanceTerms terms = new RefinanceTerms(9_500_000.0, 0.60, 0.0495, 25, 0.01);
        double originalLoan = 4_500_000.0;
        double originalRate = 0.055;
        int originalAmort = 25;
        int yearsElapsed = 3;

        double outstanding = loanBalance(originalLoan, originalRate, originalAmort, yearsElapsed * 12);
        double newLoan = sizeNewLoan(terms);
        double fee = prepaymentFee(outstanding, terms.prepaymentFeePct);
        double netProceeds = newLoan - outstanding - fee;

        System.out.printf("outstanding_balance    %,12.0f%n", outstanding);
        System.out.printf("new_loan               %,12.0f%n", newLoan);
        System.out.printf("prepayment_fee         %,12.0f%n", fee);
        System.out.printf("net_proceeds           %,12.0f%n", netProceeds);
        System.out.printf("old_annual_service     %,12.0f%n",
                monthlyPayment(originalLoan, originalRate, originalAmort) * 12);
        System.out.printf("new_annual_service     %,12.0f%n",
                monthlyPayment(newLoan, terms.newRate, terms.newAmortYears) * 12);
        System.out.printf("fee on original principal (wrong) %,12.0f%n",
                prepaymentFee(originalLoan, terms.prepaymentFeePct));

        double[] unlevered = {-8_544_000.0, 495_000.0, 495_000.0, 374_000.0, 252_000.0, 9_091_500.0};
        double[] flows = Arrays.copyOf(unlevered, unlevered.length);
        int holdYears = unlevered.length - 1;
        double oldService = monthlyPayment(originalLoan, originalRate, originalAmort) * 12;
        double newService = monthlyPayment(newLoan, terms.newRate, terms.newAmortYears) * 12;

        flows[0] += originalLoan;
        for (int year = 1; year <= yearsElapsed; year++) {
            flows[year] -= oldService;
        }
        flows[yearsElapsed] += netProceeds;
        for (int year = yearsElapsed + 1; year <= holdYears; year++) {
            flows[year] -= newService;
        }
        flows[holdYears] -= loanBalance(newLoan, terms.newRate, terms.newAmortYears,
                (holdYears - yearsElapsed) * 12);

        long[] rounded = new long[flows.length];
        for (int i = 0; i < flows.length; i++) {
            rounded[i] = Math.round(flows[i]);
        }
        System.out.println(Arrays.toString(rounded));

        try {
            new RefinanceTerms(9_500_000.0, 1.4, 0.0495, 25, 0.01);
        } catch (IllegalArgumentException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}