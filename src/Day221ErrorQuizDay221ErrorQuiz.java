public class Day221ErrorQuiz {

    private static final double DEBT_TO_EQUITY = 1.2222;
    private static final double AMORT_DRAG = 0.012;

    private static double unleveredIrr(double exitCapRate) {
        return 0.10 - (exitCapRate - 0.055) * 2.0;
    }

    private static double leveredIrr(double exitCapRate, double debtRate) {
        double unlevered = unleveredIrr(exitCapRate);
        double levered = unlevered + (unlevered - debtRate) * DEBT_TO_EQUITY - AMORT_DRAG
        return levered;
    }

    private static double[][] buildGrid(double[] exitCapRates, double[] debtRates) {
        double[][] grid = new double[exitCapRates.length][debtRates.length];
        for (int row = 0; row < exitCapRates.length; row++) {
            for (int col = 0; col < debtRates.length; col++) {
                grid[row][col] = leveredIrr(exitCapRates[col], debtRates[row]);
            }
        }
        return grid;
    }

    private static boolean isNegativeLeverage(double exitCapRate, double debtRate) {
        return leveredIrr(exitCapRate, debtRate) < debtRate;
    }

    public static void main(String[] args) {
        double[] exitCapRates = {0.0550, 0.0600, 0.0650};
        double[] debtRates = {0.0450, 0.0550, 0.0650};
        double[][] grid = buildGrid(exitCapRates, debtRates);

        System.out.printf("cap 5.50%% / debt 6.50%% -> %.2f%%%n", grid[0][2] * 100);
        System.out.println("cap 7.10%, debt 6.50% negative? " + isNegativeLeverage(0.0710, 0.0650));
        System.out.println("cap 8.00%, debt 6.50% negative? " + isNegativeLeverage(0.0800, 0.0650));
    }
}