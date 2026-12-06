package tvmis_villegas.util;

import java.awt.Component;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.util.function.Supplier;
import tvmis_villegas.ui.UiKit;
import tvmis_villegas.ui.Icons;

/**
 * Automatically populates a {@link JTable} with data, handling empty states,
 * error banners, and optional periodic refresh.
 *
 * <p>TVMIS admin tables previously showed blank tables when data failed to load
 * or was empty, with errors written only to the log. This utility wraps table
 * loading so the user always sees either real data, a clear empty-state panel,
 * or a visible error banner.</p>
 *
 * <pre>
 * AutoTableLoader loader = new AutoTableLoader(this, panel, table, scrollPane);
 * loader.emptyIcon(Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500))
 *       .emptyTitle("No records found")
 *       .emptySubtitle("No data matches your criteria.")
 *       .load(() -> {
 *           // populate table model...
 *           return null;
 *       })
 *       .refresh();
 * </pre>
 */
public class AutoTableLoader {

    private final Component parent;
    private final JPanel container;   // panel that holds the scroll (BorderLayout.CENTER)
    private final JTable table;
    private final JScrollPane scroll;

    private javax.swing.Icon emptyIcon;
    private String emptyTitle = "No records found";
    private String emptySubtitle = "No data available.";
    private String emptyPanelName = "autoTableEmptyState";

    private boolean autoRefreshEnabled = false;
    private int autoRefreshSeconds = 60;
    private javax.swing.Timer refreshTimer;

    private Supplier<Void> loadAction;

    public AutoTableLoader(Component parent, JPanel container, JTable table, JScrollPane scroll) {
        this.parent = parent;
        this.container = container;
        this.table = table;
        this.scroll = scroll;
    }

    /** Icon shown in the empty state. */
    public AutoTableLoader emptyIcon(javax.swing.Icon icon) {
        this.emptyIcon = icon;
        return this;
    }

    /** Title shown in the empty state. */
    public AutoTableLoader emptyTitle(String title) {
        this.emptyTitle = title;
        return this;
    }

    /** Subtitle shown in the empty state. */
    public AutoTableLoader emptySubtitle(String subtitle) {
        this.emptySubtitle = subtitle;
        return this;
    }

    /** Enable automatic refresh every N seconds (minimum 10). */
    public AutoTableLoader autoRefresh(int seconds) {
        this.autoRefreshEnabled = true;
        this.autoRefreshSeconds = Math.max(10, seconds);
        return this;
    }

    /**
     * Set the data-loading action. Called on every load; should populate the
     * table model and return {@code null}.
     */
    public AutoTableLoader load(Supplier<Void> action) {
        this.loadAction = action;
        return this;
    }

    /** Execute the load action now, showing empty state or error as needed. */
    public void refresh() {
        stopTimer();
        if (autoRefreshEnabled) {
            refreshTimer = new javax.swing.Timer(autoRefreshSeconds * 1000, e -> runLoad());
            refreshTimer.setRepeats(true);
            refreshTimer.start();
        }
        runLoad();
    }

    /** Stop any running auto-refresh timer. */
    public void stop() {
        stopTimer();
    }

    private void stopTimer() {
        if (refreshTimer != null) {
            refreshTimer.stop();
            refreshTimer = null;
        }
    }

    private void runLoad() {
        if (loadAction == null) {
            return;
        }
        try {
            loadAction.get();
            int rows = table.getRowCount();
            if (rows == 0 || isOnlyEmptyRow()) {
                showEmptyState();
            } else {
                showTable();
            }
        } catch (Exception ex) {
            tvmis_villegas.util.ErrorReporter.unexpected("AutoTableLoader", ex);
            UiNotify.error(parent, "Failed to load data: " + ex.getMessage(), "Load Error");
        }
    }

    private boolean isOnlyEmptyRow() {
        if (table.getRowCount() != 1) {
            return false;
        }
        Object v0 = table.getValueAt(0, 0);
        return v0 != null && v0.toString().equalsIgnoreCase("No records found");
    }

    private void showTable() {
        hideEmptyState();
        if (scroll.getParent() == null && container != null) {
            container.add(scroll, BorderLayout.CENTER);
        }
        container.revalidate();
        container.repaint();
    }

    private void showEmptyState() {
        hideEmptyState();
        if (container == null) {
            return;
        }
        javax.swing.Icon icon = emptyIcon != null
                ? emptyIcon
                : Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500);
        JPanel empty = UiKit.emptyStatePanel(icon, emptyTitle, emptySubtitle);
        empty.setName(emptyPanelName);
        container.add(empty, BorderLayout.CENTER);
        container.revalidate();
        container.repaint();
    }

    private void hideEmptyState() {
        if (container == null) {
            return;
        }
        for (java.awt.Component c : container.getComponents()) {
            if (c instanceof JPanel p && emptyPanelName.equals(p.getName())) {
                container.remove(p);
                break;
            }
        }
        if (scroll.getParent() == null && container != null) {
            container.add(scroll, BorderLayout.CENTER);
        }
    }
}
