import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Day226ErrorQuiz {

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
            this.session = session
        }

        List<String> scenarios() {
            if (this.loadedScenarios != null) {
                return this.loadedScenarios;
            }
            if (this.session == null || !this.session.open) {
                return List.of();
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

    /** Correct on purpose: the quiz needs data to exist before you start. */
    private static void seed(Store store, String name, List<String> labels) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            session.stage(() -> {
                int id = store.nextId++;
                store.deals.put(id, name);
                store.scenarios.put(id, List.copyOf(labels));
            });
            session.commit();
        }
    }

    private static void saveDeal(Store store, String name, List<String> labels) {
        try (UnitOfWork session = new UnitOfWork(store)) {
            session.stage(() -> {
                int id = store.nextId++;
                store.deals.put(id, name);
                store.scenarios.put(id, List.copyOf(labels));
            });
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
        seed(store, "Riverside Estate", List.of("base", "upside", "downside"));
        seed(store, "Northgate Retail", List.of("base"));
        int before = store.deals.size();

        saveDeal(store, "Eastside Industrial", List.of("base"));
        System.out.println("deals before " + before + ", after saveDeal " + store.deals.size());

        StoredDeal lazy = findLazily(store, 1);
        try {
            System.out.println("lazy scenarios: " + lazy.scenarios());
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}