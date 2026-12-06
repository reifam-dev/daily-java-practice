import java.util.Arrays;

/**
 * A tool other people run needs three things the library underneath does
 * not. A dispatcher that prints usage instead of indexing past the end of
 * args when it is run bare. Arguments converted to the type they mean,
 * since argv is always Strings and Double.parseDouble is where a bad value
 * must be caught. And honest exit codes: 0 only on success, 2 for a usage
 * error, 1 for input that parsed but could not be used - a tool that exits
 * 0 on failure breaks every && chain and every CI step after it. Note the
 * Java-specific trap: a subcommand from argv is NOT interned, so it must be
 * compared with equals, never with ==. run() returns the code and only
 * main calls System.exit.
 */
public class Day223Cli {

    private static final int EXIT_OK = 0;
    private static final int EXIT_DATA_ERROR = 1;
    private static final int EXIT_USAGE_ERROR = 2;

    private static final String USAGE = """
            usage: underwrite COMMAND [options]
              run   DEAL_RENT CAP_RATE      exit value at one cap rate
              sweep DEAL_RENT FROM TO STEP  exit value over a range""";

    private static double valueAtCapRate(double passingRent, double capRate) {
        if (capRate <= 0.0) {
            throw new IllegalArgumentException("cap rate must be positive");
        }
        return passingRent / capRate;
    }

    private static int run(String[] args) {
        if (args.length == 0) {
            System.err.println(USAGE);
            return EXIT_USAGE_ERROR;
        }
        String command = args[0];
        try {
            if (command.equals("run")) {
                if (args.length < 3) {
                    System.err.println("error: run needs DEAL_RENT and CAP_RATE");
                    return EXIT_USAGE_ERROR;
                }
                double rent = Double.parseDouble(args[1]);
                double capRate = Double.parseDouble(args[2]);
                System.out.printf("exit value at %.2f%%: GBP %,.0f%n",
                        capRate * 100, valueAtCapRate(rent, capRate));
            } else if (command.equals("sweep")) {
                if (args.length < 5) {
                    System.err.println("error: sweep needs DEAL_RENT, FROM, TO and STEP");
                    return EXIT_USAGE_ERROR;
                }
                double rent = Double.parseDouble(args[1]);
                double low = Double.parseDouble(args[2]);
                double high = Double.parseDouble(args[3]);
                double step = Double.parseDouble(args[4]);
                if (step <= 0.0) {
                    throw new IllegalArgumentException("step must be positive");
                }
                for (double rate = low; rate <= high + 1e-12; rate += step) {
                    System.out.printf("%.2f%%  GBP %,.0f%n", rate * 100, valueAtCapRate(rent, rate));
                }
            } else {
                System.err.println("error: unknown command " + command);
                System.err.println(USAGE);
                return EXIT_USAGE_ERROR;
            }
        } catch (NumberFormatException e) {
            System.err.println("error: not a number: " + e.getMessage());
            return EXIT_DATA_ERROR;
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            return EXIT_DATA_ERROR;
        }
        return EXIT_OK;
    }

    private static String[] asRuntimeArgs(String... parts) {
        return Arrays.stream(parts).map(part -> new String(part)).toArray(String[]::new);
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            System.exit(run(args));
        }
        System.out.println("bare:          exit " + run(asRuntimeArgs()));
        System.out.println("run:           exit " + run(asRuntimeArgs("run", "430000", "0.06")));
        System.out.println("override:      exit " + run(asRuntimeArgs("run", "430000", "0.065")));
        System.out.println("sweep:         exit "
                + run(asRuntimeArgs("sweep", "430000", "0.055", "0.065", "0.005")));
        System.out.println("bad number:    exit " + run(asRuntimeArgs("run", "430000", "six")));
        System.out.println("unknown cmd:   exit " + run(asRuntimeArgs("explode", "1")));
    }
}