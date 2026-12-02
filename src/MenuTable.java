import java.util.ArrayList;
import java.util.List;

/**
 * Draws arrays of rows as aligned, boxed console tables. Every menu in the game uses this, so all
 * menus share one look: a title bar, column headers, labeled sections, and numbered rows.
 */
public final class MenuTable {
    private enum Kind { ROW, SECTION, NOTE }

    private record Line(Kind kind, String[] cells) { }

    private final String title;
    private final String[] columns;
    private final boolean[] rightAligned;
    private final List<Line> lines = new ArrayList<>();
    private boolean showHeader = true;

    public MenuTable(String title, String... columns) {
        if (columns == null || columns.length == 0) throw new IllegalArgumentException("A table needs at least one column");
        this.title = title;
        this.columns = columns.clone();
        this.rightAligned = new boolean[columns.length];
    }

    /** Right-aligns the given columns, which suits numbers. */
    public MenuTable alignRight(int... columnIndexes) {
        for (int column : columnIndexes) rightAligned[column] = true;
        return this;
    }

    /** Hides the column header row, for simple numbered menus. */
    public MenuTable hideHeader() {
        showHeader = false;
        return this;
    }

    /** Adds a labeled divider that spans the whole table. */
    public MenuTable section(String text) {
        lines.add(new Line(Kind.SECTION, new String[] {text}));
        return this;
    }

    /** Adds a line of extra detail that spans the whole table. */
    public MenuTable note(String text) {
        lines.add(new Line(Kind.NOTE, new String[] {text}));
        return this;
    }

    /** Adds a row. Missing trailing cells are left blank. */
    public MenuTable row(String... cells) {
        if (cells.length > columns.length) throw new IllegalArgumentException("Too many cells for this table");
        String[] full = new String[columns.length];
        for (int i = 0; i < columns.length; i++) full[i] = i < cells.length && cells[i] != null ? cells[i] : "";
        lines.add(new Line(Kind.ROW, full));
        return this;
    }

    public void print() {
        System.out.print(render());
    }

    /** Prints a numbered menu from an array of options, with an optional 0 option at the bottom. */
    public static void printMenu(String title, String[] options, String zeroLabel) {
        MenuTable menu = new MenuTable(title, "#", "Option").alignRight(0).hideHeader();
        for (int i = 0; i < options.length; i++) menu.row(String.valueOf(i + 1), options[i]);
        if (zeroLabel != null) menu.row("0", zeroLabel);
        menu.print();
    }

    public String render() {
        int[] widths = new int[columns.length];
        for (int i = 0; i < columns.length; i++) widths[i] = showHeader ? columns[i].length() : 0;
        int spanWidth = title == null ? 0 : title.length();
        for (Line line : lines) {
            if (line.kind() == Kind.ROW) {
                for (int i = 0; i < columns.length; i++) widths[i] = Math.max(widths[i], line.cells()[i].length());
            } else {
                spanWidth = Math.max(spanWidth, line.cells()[0].length());
            }
        }
        int inner = innerWidth(widths);
        if (spanWidth > inner) {
            widths[widths.length - 1] += spanWidth - inner;
            inner = spanWidth;
        }

        String rule = rule(widths, '-');
        StringBuilder out = new StringBuilder();
        if (title != null) {
            out.append('+').append("-".repeat(inner + 2)).append("+\n");
            out.append(spanRow(title, inner));
        }
        out.append(rule);
        if (showHeader) {
            out.append(cellRow(columns, widths, new boolean[columns.length]));
            out.append(rule(widths, '='));
        }
        boolean afterRule = true;
        for (Line line : lines) {
            switch (line.kind()) {
                case SECTION -> {
                    if (!afterRule) out.append(rule);
                    out.append(spanRow(line.cells()[0], inner)).append(rule);
                    afterRule = true;
                }
                case NOTE -> {
                    out.append(spanRow(line.cells()[0], inner));
                    afterRule = false;
                }
                case ROW -> {
                    out.append(cellRow(line.cells(), widths, rightAligned));
                    afterRule = false;
                }
            }
        }
        if (!afterRule) out.append(rule);
        return out.toString();
    }

    private static int innerWidth(int[] widths) {
        int total = 3 * (widths.length - 1);
        for (int width : widths) total += width;
        return total;
    }

    private static String rule(int[] widths, char fill) {
        StringBuilder line = new StringBuilder("+");
        for (int width : widths) line.append(String.valueOf(fill).repeat(width + 2)).append('+');
        return line.append('\n').toString();
    }

    private static String spanRow(String text, int inner) {
        return "| " + pad(text, inner, false) + " |\n";
    }

    private static String cellRow(String[] cells, int[] widths, boolean[] alignRight) {
        StringBuilder line = new StringBuilder("|");
        for (int i = 0; i < cells.length; i++) {
            line.append(' ').append(pad(cells[i], widths[i], alignRight[i])).append(" |");
        }
        return line.append('\n').toString();
    }

    private static String pad(String text, int width, boolean right) {
        String padding = " ".repeat(width - text.length());
        return right ? padding + text : text + padding;
    }
}
