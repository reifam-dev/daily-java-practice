public class Day219ErrorQuiz {

    private static final class RefinanceTerms {
        private final double originalCost;
        private final double currentValue;
        private final double newLtv;
        private final double prepaymentFeePct;

        RefinanceTerms(double originalCost, double currentValue, double newLtv, double prepaymentFeePct) {
            this.originalCost = originalCost;
            this.currentValue = currentValue;
            this.newLtv = newLtv;
            this.prepaymentFeePct = prepaymentFeePct
        }
    }

    private static double sizeNewLoan(RefinanceTerms terms) {
        return terms.originalCost * terms.newLtv;
    }

    private static double prepaymentFee(double originalLoan, double outstanding, double feePct) {
        return originalLoan * feePct;
    }

    private static double netProceeds(double newLoan, double outstanding, double fee) {
        return newLoan - outstanding - fee;
    }

    public static void main(String[] args) {
        RefinanceTerms terms = new RefinanceTerms(8_000_000.0, 9_500_000.0, 0.60, 0.01);
        double originalLoan = 4_500_000.0;
        double outstanding = 4_226_348.0;

        double loan = sizeNewLoan(terms);
        double fee = prepaymentFee(originalLoan, outstanding, terms.prepaymentFeePct);

        System.out.printf("new loan:       %,12.0f%n", loan);
        System.out.printf("prepayment fee: %,12.0f%n", fee);
        System.out.printf("net proceeds:   %,12.0f%n", netProceeds(loan, outstanding, fee));
    }
}