import java.util.ArrayList;
import java.util.List;

/**
 * Putting levered IRR in a sensitivity grid adds a second dimension of
 * risk, because the debt rate changes both the cash flows and whether
 * leverage helps at all. Three traps: a grid is indexed grid[row][column]
 * and the row axis is whichever list the outer loop walks, so transposing
 * it silently reports the wrong cell; negative leverage is a property of
 * the ASSET against the debt, so it is the UNLEVERED return that must be
 * compared with the debt rate; and a rate printed with %% is already
 * scaled, so multiplying by a hundred first gives 1552.21% not 15.52%.
 */
public class Day221LeveredIrrGrid {

    private static final double DEBT_TO_EQUITY = 1.2222;
    private static final double AMORT_DRAG = 0.012;

    private static double unleveredIrr(double exitCapRate) {
        return 0.10 - (exitCapRate - 0.055) * 2.0;
    }

    private static double leveredIrr(double exitCapRate, double debtRate) {
        double unlevered = unleveredIrr(exitCapRate);
        return unlevered + (unlevered - debtRate) * DEBT_TO_EQUITY - AMORT_DRAG;
    }

    private static double[][] buildGrid(double[] exitCapRates, double[] debtRates) {
        if (exitCapRates.length == 0 || debtRates.length == 0) {
            throw new IllegalArgumentException("both axes need at least one value");
        }
        double[][] grid = new double[exitCapRates.length][debtRates.length];
        for (int row = 0; row < exitCapRates.length; row++) {
            for (int col = 0; col < debtRates.length; col++) {
                grid[row][col] = leveredIrr(exitCapRates[row], debtRates[col]);
            }
        }
        return grid;
    }

    private static boolean isNegativeLeverage(double exitCapRate, double debtRate) {
        return unleveredIrr(exitCapRate) < debtRate;
    }

    private static String formatRow(double[] row) {
        StringBuilder out = new StringBuilder();
        for (double value : row) {
            out.append(String.format("%8.2f%%", value * 100));
        }
        return out.toString();
    }

    public static void main(String[] args) {
        double[] exitCapRates = {0.0550, 0.0600, 0.0650};
        double[] debtRates = {0.0450, 0.0550, 0.0650};
        double[][] grid = buildGrid(exitCapRates, debtRates);

        StringBuilder header = new StringBuilder("exit cap |");
        for (double rate : debtRates) {
            header.append(String.format("%8.2f%%", rate * 100));
        }
        System.out.println(header);
        System.out.println("-".repeat(header.length()));
        for (int row = 0; row < exitCapRates.length; row++) {
            System.out.printf("%7.2f%% |%s%n", exitCapRates[row] * 100, formatRow(grid[row]));
        }

        System.out.printf("%ngrid[0][2] = cap %.2f%%, debt %.2f%%: %.2f%%%n",
                exitCapRates[0] * 100, debtRates[2] * 100, grid[0][2] * 100);

        List<String> zone = new ArrayList<>();
        for (double capRate : new double[]{0.0550, 0.0650, 0.0710, 0.0800}) {
            if (isNegativeLeverage(capRate, 0.0650)) {
                zone.add(String.format("%.2f%%", capRate * 100));
            }
        }
        System.out.println("negative leverage at debt 6.50% for exit caps " + zone);
    }
}