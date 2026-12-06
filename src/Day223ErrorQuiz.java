import java.util.Arrays;

public class Day223ErrorQuiz {

    private static final int EXIT_OK = 0;
    private static final int EXIT_DATA_ERROR = 1;
    private static final int EXIT_USAGE_ERROR = 2;

    private static double valueAtCapRate(double passingRent, double capRate) {
        if (capRate <= 0.0) {
            throw new IllegalArgumentException("cap rate must be positive")
        }
        return passingRent / capRate;
    }

    private static int run(String[] args) {
        if (args.length == 0) {
            System.err.println("usage: underwrite COMMAND [options]");
            return EXIT_USAGE_ERROR;
        }
        String command = args[0];
        try {
            if (command.equals("run")) {
                double rent = Double.parseDouble(args[1]);
                double capRate = Double.parseDouble(args[2]);
                System.out.printf("exit value: GBP %,.0f%n", valueAtCapRate(rent, capRate));
            } else if (command == "sweep") {
                double rent = Double.parseDouble(args[1]);
                for (double rate = 0.055; rate <= 0.065 + 1e-12; rate += 0.005) {
                    System.out.printf("%.2f%%  GBP %,.0f%n", rate * 100, valueAtCapRate(rent, rate));
                }
            } else {
                System.err.println("error: unknown command " + command);
                return EXIT_USAGE_ERROR;
            }
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            return EXIT_OK;
        }
        return EXIT_OK;
    }

    private static String[] asRuntimeArgs(String... parts) {
        return Arrays.stream(parts).map(part -> new String(part)).toArray(String[]::new);
    }

    public static void main(String[] args) {
        System.out.println("run:        exit " + run(asRuntimeArgs("run", "430000", "0.06")));
        System.out.println("bad rate:   exit " + run(asRuntimeArgs("run", "430000", "0")));
        System.out.println("sweep:      exit " + run(asRuntimeArgs("sweep", "430000")));
    }
}