import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A deal has many scenarios, and persisting that brings three lessons that
 * hold whatever the library. A unit of work must be COMMITTED: staging a
 * new row and then closing the session discards it, and the only proof a
 * save worked is a count read back afterwards. A lazily loaded child
 * collection belongs to its session, so reading it after the session
 * closes must fail loudly rather than return an empty list - silently
 * empty is how a report comes out blank. And what a finder returns decides
 * what the caller may safely touch, so a finder that promises children
 * must load them while the session is open. No JDBC driver and no
 * cross-file imports, so the store is an in-memory map.
 */
public class Day226DealRepository {

    private static final class Store {
        private final Map<Integer, String> deals = new LinkedHashMap<>();
        private final Map<Integer, List<String>> scenarios = new LinkedHashMap<>();
        private int nextId = 1;
    }

    private static final class StoredDeal {
        private final int id;
        private final String name;
        private final List<String> loadedScenarios;
        private final UnitOfWork session;

        StoredDeal(int id, String name, List<String> loadedScenarios, UnitOfWork session) {
            this.id = id;
            this.name = name;
            this.loadedScenarios = loadedScenarios;
            this.session = session;
        }

        /** Eagerly loaded children are safe forever; lazy ones need the session. */
        List<String> scenarios() {
            if (this.loadedScenarios != null) {
                return this.loadedScenarios;
            }
            if (this.session == null || !this.session.open) {
                throw new IllegalStateException(
                        "scenarios for deal " + this.id + " were never loaded and the session is closed");
            }
            return this.session.store.scenarios.getOrDefault(this.id, List.of());
        }
    }

    private static final class UnitOfWork implements AutoCloseable {
        private final Store store;
        private final List<Runnable> pending = new ArrayList<>();
        private boolean open = true;

        UnitOfWork(Store store) {
            this.store = store;
        }

        void stage(Runnable write) {
            this.pending.add(write);
        }

        void commit() {
            for (Runnable write : this.pending) {
                write.run();
            }
            this.pending.clear();
        }

        @Override
        public void close() {
            this.pending.clear();
            this.open = false;
        }
    }

    private static void saveDeal(Store store, String name, List<String> labels) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            session.stage(() -> {
                int id = store.nextId++;
                store.deals.put(id, name);
                store.scenarios.put(id, List.copyOf(labels));
            });
            session.commit();
        }
    }

    private static int dealCount(Store store) {
        return store.deals.size();
    }

    /** Promises children, so it loads them while the session is open. */
    private static Optional<StoredDeal> findWithScenarios(Store store, int id) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            String name = store.deals.get(id);
            if (name == null) {
                return Optional.empty();
            }
            List<String> eager = List.copyOf(store.scenarios.getOrDefault(id, List.of()));
            return Optional.of(new StoredDeal(id, name, eager, session));
        }
    }

    /** Returns names only, so it makes no promise about children. */
    private static List<String> allDealNames(Store store) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            return List.copyOf(session.store.deals.values());
        }
    }

    private static StoredDeal findLazily(Store store, int id) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            String name = store.deals.get(id);
            return name == null ? null : new StoredDeal(id, name, null, session);
        }
    }

    public static void main(String[] args) {
        Store store = new Store();
        saveDeal(store, "Riverside Estate", List.of("base", "upside", "downside"));
        saveDeal(store, "Northgate Retail", List.of("base"));
        System.out.println("committed deals: " + dealCount(store));
        System.out.println("deal names: " + allDealNames(store));

        findWithScenarios(store, 1).ifPresent(deal ->
                System.out.println(deal.name + " scenarios (eager): " + deal.scenarios()));
        System.out.println("missing id returns " + findWithScenarios(store, 9999));

        StoredDeal lazy = findLazily(store, 1);
        try {
            System.out.println(lazy.scenarios());
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}