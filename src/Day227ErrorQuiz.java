import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Day227ErrorQuiz {

    private static final class Column {
        private final String name;
        private boolean nullable;

        Column(String name, boolean nullable) {
            this.name = name;
            this.nullable = nullable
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
                        throw new IllegalStateException("NOT NULL constraint failed: " + name);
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

    private static void upgradeAddSector(Table table) {
        table.addColumn("sector", true, null);
        table.setNullable("sector", false);
    }

    private static void downgradeAddSector(Table table) {
        table.setNullable("sector", true);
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
        try {
            upgradeAddSector(table);
            System.out.println("after upgrade:   " + table.columnNames());
            System.out.println("backfilled rows: " + table.rows);
        } catch (IllegalStateException e) {
            System.out.println("Crashed on upgrade: " + e.getMessage());
        }

        downgradeAddSector(table);
        System.out.println("after downgrade: " + table.columnNames());
    }
}