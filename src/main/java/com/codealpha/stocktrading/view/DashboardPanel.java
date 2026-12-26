package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.model.PortfolioSnapshot;
import com.codealpha.stocktrading.model.PortfolioSummary;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.util.Money;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dashboard page: performance chart, top movers, allocation and the latest orders at a glance. */
public class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH);

    private final LineChart equityChart = new LineChart("Portfolio value over time", 260);
    private final MoversPanel movers = new MoversPanel();
    private final AllocationBar allocation = new AllocationBar();
    private final HistoryTableModel recentModel = new HistoryTableModel();

    public DashboardPanel() {
        super(new GridBagLayout());
        setOpaque(false);

        equityChart.setEmptyMessage("Performance history will appear here");
        equityChart.setLineColor(Theme.INDIGO);
        equityChart.setYFormat(v -> Money.format(v, 0));

        JTable table = new JTable(recentModel);
        // the Total column is left out here, the full table is on the History page
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(5));
        TableStyle.apply(table, new int[]{128, 54, 120, 44, 92, 100});
        table.setRowHeight(30);
        table.setRowSelectionAllowed(false);
        table.getColumnModel().getColumn(0).setCellRenderer(new Renderers.TimeCell());
        table.getColumnModel().getColumn(1).setCellRenderer(new Renderers.TypeCell());
        table.getColumnModel().getColumn(3).setCellRenderer(new Renderers.CenterCell());
        table.getColumnModel().getColumn(4).setCellRenderer(new Renderers.MoneyCell());
        table.getColumnModel().getColumn(5).setCellRenderer(new Renderers.SignedMoneyCell());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        JLabel recentTitle = new JLabel("Recent orders");
        recentTitle.setFont(recentTitle.getFont().deriveFont(Font.BOLD, recentTitle.getFont().getSize2D() + 1f));
        CardPanel recent = new CardPanel(new BorderLayout(0, 10));
        recent.add(recentTitle, BorderLayout.NORTH);
        recent.add(scroll, BorderLayout.CENTER);

        // left column: performance chart over the latest orders
        JPanel leftColumn = new JPanel(new GridBagLayout());
        leftColumn.setOpaque(false);
        GridBagConstraints lc = new GridBagConstraints();
        lc.fill = GridBagConstraints.BOTH;
        lc.gridx = 0;
        lc.weightx = 1;
        lc.gridy = 0;
        lc.weighty = 0.56;
        lc.insets = new Insets(0, 0, 8, 0);
        leftColumn.add(new Reveal(equityChart), lc);
        lc.gridy = 1;
        lc.weighty = 0.44;
        lc.insets = new Insets(8, 0, 0, 0);
        leftColumn.add(new Reveal(recent), lc);

        // right column: top movers, allocation, quick guide
        JPanel rightColumn = new JPanel(new GridBagLayout());
        rightColumn.setOpaque(false);
        GridBagConstraints rc = new GridBagConstraints();
        rc.fill = GridBagConstraints.BOTH;
        rc.gridx = 0;
        rc.weightx = 1;
        rc.gridy = 0;
        rc.weighty = 0;
        rc.insets = new Insets(0, 0, 8, 0);
        rightColumn.add(new Reveal(movers), rc);
        rc.gridy = 1;
        rc.insets = new Insets(8, 0, 8, 0);
        rightColumn.add(new Reveal(allocation), rc);
        rc.gridy = 2;
        rc.weighty = 1;
        rc.insets = new Insets(8, 0, 0, 0);
        rightColumn.add(new Reveal(new TipCard()), rc);

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.gridy = 0;
        gc.weighty = 1;
        gc.gridx = 0;
        gc.weightx = 0.6;
        gc.insets = new Insets(0, 0, 0, 8);
        add(leftColumn, gc);
        gc.gridx = 1;
        gc.weightx = 0.4;
        gc.insets = new Insets(0, 8, 0, 0);
        add(rightColumn, gc);
    }

    public void showEquity(List<PortfolioSnapshot> snapshots, PortfolioSummary summary) {
        List<Double> values = new ArrayList<>();
        for (PortfolioSnapshot snapshot : snapshots) {
            values.add(snapshot.equity().doubleValue());
        }
        String start = "";
        String end = "";
        if (!snapshots.isEmpty()) {
            PortfolioSnapshot first = snapshots.get(0);
            PortfolioSnapshot last = snapshots.get(snapshots.size() - 1);
            boolean sameDay = first.time().toLocalDate().equals(last.time().toLocalDate());
            DateTimeFormatter format = sameDay ? TIME_ONLY : DAY_TIME;
            start = first.time().format(format);
            end = last.time().format(format);
        }
        equityChart.setData(values, start, end);
        equityChart.setHeadline(Money.format(summary.totalEquity()) + "  "
                + Money.formatPercent(summary.totalReturnPercent()),
                Theme.pnlColor(summary.totalPnl().signum()));
    }

    public void showMovers(List<Stock> stocks) {
        movers.update(stocks);
    }

    public void showAllocation(List<HoldingView> holdings) {
        allocation.setHoldings(holdings);
    }

    public void showRecent(List<Transaction> newestFirst) {
        recentModel.setRows(newestFirst.subList(0, Math.min(5, newestFirst.size())));
    }

    /** Small card with the "how it works" hints for new users. */
    private static final class TipCard extends CardPanel {
        private static final long serialVersionUID = 1L;

        TipCard() {
            super(new BorderLayout(0, 8));
            JLabel title = new JLabel("Quick guide");
            title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 1f));
            JLabel text = new JLabel("<html><body style='width:230px'>"
                    + "1. Open <b>Market</b> and select a stock.<br><br>"
                    + "2. Use the <b>order ticket</b> to buy or sell at the live price.<br><br>"
                    + "3. Click a <b>star</b> to add a stock to your Watchlist.<br><br>"
                    + "4. Watch your profit grow in <b>Portfolio</b> and <b>History</b>.<br><br>"
                    + "Everything is saved in the SQLite database automatically."
                    + "</body></html>");
            text.setVerticalAlignment(JLabel.TOP);
            setPreferredSize(new java.awt.Dimension(300, 200));
            add(title, BorderLayout.NORTH);
            add(text, BorderLayout.CENTER);
        }
    }
}
