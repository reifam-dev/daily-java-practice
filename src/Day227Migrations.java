import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A migration runs against a table that already holds rows, which is what
 * separates it from creating a schema from scratch. Three rules. Adding a
 * NOT NULL column in one step fails on a populated table, so the safe
 * shape is expand, backfill, contract: add it nullable, fill every row,
 * then tighten - three reversible steps instead of one that cannot run.
 * Every upgrade needs a downgrade that actually reverses it, and the only
 * proof is to run both and compare the columns. And an applied revision
 * must be RECORDED, or the next run applies it a second time. No database
 * driver and no cross-file imports, so the table is modelled in memory and
 * enforces its own constraints.
 */
public class Day227Migrations {

    private static final class Column {
        private final String name;
        private boolean nullable;

        Column(String name, boolean nullable) {
            this.name = name;
            this.nullable = nullable;
        }
    }

    private static final class Table {
        private final List<Column> columns = new ArrayList<>();
        private final List<Map<String, String>> rows = new ArrayList<>();

        void addColumn(String name, boolean nullable, String serverDefault) {
            if (!nullable && serverDefault == null && !this.rows.isEmpty()) {
                throw new IllegalStateException(
                        "cannot add a NOT NULL column with default value NULL: " + name);
            }
            this.columns.add(new Column(name, nullable));
            for (Map<String, String> row : this.rows) {
                row.put(name, serverDefault);
            }
        }

        void dropColumn(String name) {
            this.columns.removeIf(column -> column.name.equals(name));
            for (Map<String, String> row : this.rows) {
                row.remove(name);
            }
        }

        void setNullable(String name, boolean nullable) {
            if (!nullable) {
                for (Map<String, String> row : this.rows) {
                    if (row.get(name) == null) {
                        throw new IllegalStateException(
                                "NOT NULL constraint failed: " + name);
                    }
                }
            }
            for (Column column : this.columns) {
                if (column.name.equals(name)) {
                    column.nullable = nullable;
                }
            }
        }

        void backfill(String name, String value) {
            for (Map<String, String> row : this.rows) {
                if (row.get(name) == null) {
                    row.put(name, value);
                }
            }
        }

        List<String> columnNames() {
            List<String> names = new ArrayList<>();
            for (Column column : this.columns) {
                names.add(column.name);
            }
            return names;
        }
    }

    private static final Set<String> APPLIED = new LinkedHashSet<>();

    private static void upgradeAddSector(Table table) {
        table.addColumn("sector", true, null);
        table.backfill("sector", "logistics");
        table.setNullable("sector", false);
    }

    private static void downgradeAddSector(Table table) {
        table.dropColumn("sector");
    }

    private static String applyOnce(Table table, String revisionId) {
        if (APPLIED.contains(revisionId)) {
            return "skipped";
        }
        table.addColumn("scenario_count", false, "0");
        APPLIED.add(revisionId);
        return "applied";
    }

    private static Table seed() {
        Table table = new Table();
        table.columns.add(new Column("id", false));
        table.columns.add(new Column("name", false));
        for (String name : List.of("Riverside", "Northgate")) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("id", String.valueOf(table.rows.size() + 1));
            row.put("name", name);
            table.rows.add(row);
        }
        return table;
    }

    public static void main(String[] args) {
        Table table = seed();
        System.out.println("before:          " + table.columnNames());

        try {
            table.addColumn("sector", false, null);
            System.out.println("one-step NOT NULL add: succeeded");
        } catch (IllegalStateException e) {
            System.out.println("one-step NOT NULL add rejected: " + e.getMessage());
        }

        upgradeAddSector(table);
        System.out.println("after upgrade:   " + table.columnNames());
        System.out.println("backfilled rows: " + table.rows);

        downgradeAddSector(table);
        System.out.println("after downgrade: " + table.columnNames());

        Table other = seed();
        String first = applyOnce(other, "r2");
        String second = applyOnce(other, "r2");
        System.out.println("applyOnce twice: " + first + ", then " + second);
        System.out.println("recorded:        " + APPLIED);
    }
}