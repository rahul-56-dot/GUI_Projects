package restaurant_package;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class daily_tally_page extends JFrame implements ActionListener {

    private JTable table;
    private DefaultTableModel model;
    private JButton dailyBtn, weeklyBtn, monthlyBtn, refreshBtn,backbtn;
    private JLabel titleLabel;
    private Connection conn;

    // Date range components
    private JTextField startDateField, endDateField;
    private JButton generateRangeBtn;

    public daily_tally_page() {
        // Frame setup
        setTitle("Sales Summary - Daily / Weekly / Monthly");
        setSize(1700, 900);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(245, 248, 255));

        // ===== Title Label =====
        titleLabel = new JLabel("Restaurant Sales Summary", JLabel.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(new Color(30, 60, 100));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(15, 0, 5, 0));
        add(titleLabel, BorderLayout.NORTH);
        
        backbtn = new JButton("← Back");
        backbtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        backbtn.setForeground(Color.WHITE);
        backbtn.setBackground(new Color(25, 25, 112)); // Royal Blue
        backbtn.setFocusPainted(false);
        backbtn.setBounds(30, 30, 100, 40);
        backbtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backbtn.addActionListener(this);
        add(backbtn);

        // ===== Table Setup =====
        model = new DefaultTableModel(new String[]{
                "Period", "Start Date", "End Date", "Total Bills", "Total Sales (₹)"
        }, 0);

        table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setRowHeight(28);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(1000, 600));
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(180, 200, 230), 2));
        scrollPane.getViewport().setBackground(Color.WHITE);

        // ===== Left Range Panel =====
        JPanel rangePanel = new JPanel();
        rangePanel.setLayout(new BoxLayout(rangePanel, BoxLayout.Y_AXIS));
        rangePanel.setBackground(new Color(245, 248, 255));
        rangePanel.setBorder(BorderFactory.createTitledBorder("Custom Date Range"));

        JLabel startLabel = new JLabel("Start Date (YYYY-MM-DD):");
        startLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        startDateField = new JTextField(12);
        startDateField.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JLabel endLabel = new JLabel("End Date (YYYY-MM-DD):");
        endLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        endDateField = new JTextField(12);
        endDateField.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        generateRangeBtn = new JButton("Generate Range Tally");
        generateRangeBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        generateRangeBtn.setBackground(new Color(70, 160, 80));
        generateRangeBtn.setForeground(Color.WHITE);
        generateRangeBtn.setFocusPainted(false);
        generateRangeBtn.addActionListener(e -> generateRangeTally());

        rangePanel.add(Box.createVerticalStrut(20));
        rangePanel.add(startLabel);
        rangePanel.add(startDateField);
        rangePanel.add(Box.createVerticalStrut(15));
        rangePanel.add(endLabel);
        rangePanel.add(endDateField);
        rangePanel.add(Box.createVerticalStrut(25));
        rangePanel.add(generateRangeBtn);
        rangePanel.add(Box.createVerticalStrut(40));

        // ===== Buttons Below the Range Panel =====
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(4, 1, 10, 10));
        buttonPanel.setBackground(new Color(245, 248, 255));

        dailyBtn = new JButton("Daily Sales");
        weeklyBtn = new JButton("Weekly Sales");
        monthlyBtn = new JButton("Monthly (Custom Range)");
        refreshBtn = new JButton("Clear Table");

        JButton[] buttons = {dailyBtn, weeklyBtn, monthlyBtn, refreshBtn};
        for (JButton b : buttons) {
            b.setFont(new Font("Segoe UI", Font.BOLD, 14));
            b.setBackground(new Color(60, 120, 180));
            b.setForeground(Color.WHITE);
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(200, 35));
            b.addActionListener(this);
            buttonPanel.add(b);
        }

        rangePanel.add(buttonPanel);
        rangePanel.add(Box.createVerticalGlue());

        // ===== Center Panel (Table + Left Panel Side by Side) =====
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(new Color(245, 248, 255));

        JPanel leftPanelWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        leftPanelWrapper.setBackground(new Color(245, 248, 255));
        leftPanelWrapper.add(rangePanel);

        JPanel tableWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        tableWrapper.setBackground(new Color(245, 248, 255));
        tableWrapper.add(scrollPane);

        centerPanel.add(leftPanelWrapper, BorderLayout.WEST);
        centerPanel.add(tableWrapper, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        connectToDB();
    }

    private void connectToDB() {
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            conn = DriverManager.getConnection("jdbc:oracle:thin:@localhost:1521:xe", "RAHUL", "root");
            System.out.println("✅ Database connected!");
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database connection failed!");
        }
    }

    private void loadDailySales() {
        model.setRowCount(0);
        String sql = """
            SELECT 
                TRUNC(BILL_DATE) AS day,
                MIN(BILL_DATE) AS start_date,
                MAX(BILL_DATE) AS end_date,
                COUNT(*) AS total_bills,
                SUM(FINAL_TOTAL) AS total_sales
            FROM RESTAURANT_BILLS
            GROUP BY TRUNC(BILL_DATE)
            ORDER BY TRUNC(BILL_DATE) DESC
        """;
        loadSalesData(sql, "Daily");
    }

    private void loadWeeklySales() {
        model.setRowCount(0);
        String sql = """
            SELECT 
                TRUNC(BILL_DATE, 'IW') AS week_start,
                MIN(TRUNC(BILL_DATE, 'IW')) AS start_date,
                MAX(TRUNC(BILL_DATE, 'IW') + 6) AS end_date,
                COUNT(*) AS total_bills,
                SUM(FINAL_TOTAL) AS total_sales
            FROM RESTAURANT_BILLS
            GROUP BY TRUNC(BILL_DATE, 'IW')
            ORDER BY TRUNC(BILL_DATE, 'IW') DESC
        """;
        loadSalesData(sql, "Weekly");
    }

    private void generateRangeTally() {
        String startText = startDateField.getText().trim();
        String endText = endDateField.getText().trim();

        if (startText.isEmpty() || endText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both start and end dates!");
            return;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            String sql = """
                SELECT 
                    MIN(BILL_DATE) AS start_date,
                    MAX(BILL_DATE) AS end_date,
                    COUNT(*) AS total_bills,
                    SUM(FINAL_TOTAL) AS total_sales
                FROM RESTAURANT_BILLS
                WHERE BILL_DATE BETWEEN TO_DATE(?, 'YYYY-MM-DD') AND TO_DATE(?, 'YYYY-MM-DD')
            """;

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, startText);
                ps.setString(2, endText);
                ResultSet rs = ps.executeQuery();

                model.setRowCount(0);
                while (rs.next()) {
                    Date startDate = rs.getDate("start_date");
                    Date endDate = rs.getDate("end_date");
                    int bills = rs.getInt("total_bills");
                    double total = rs.getDouble("total_sales");

                    if (startDate != null && endDate != null) {
                        model.addRow(new Object[]{
                                "Custom Range",
                                sdf.format(startDate),
                                sdf.format(endDate),
                                bills,
                                String.format("%.2f", total)
                        });
                    } else {
                        JOptionPane.showMessageDialog(this, "No data found in this range.");
                    }
                }
            }

            titleLabel.setText("Sales Summary for Range: " + startText + " → " + endText);

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Invalid date format! Use YYYY-MM-DD");
        }
    }

    private void loadSalesData(String sql, String periodType) {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

            while (rs.next()) {
                String period = periodType;
                Date start = rs.getDate("start_date");
                Date end = rs.getDate("end_date");
                int bills = rs.getInt("total_bills");
                double total = rs.getDouble("total_sales");

                model.addRow(new Object[]{
                        period,
                        sdf.format(start),
                        sdf.format(end),
                        bills,
                        String.format("%.2f", total)
                });
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error fetching " + periodType + " sales!");
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();

        if (src == dailyBtn) {
            titleLabel.setText("Daily Sales Summary");
            loadDailySales();
        } else if (src == weeklyBtn) {
            titleLabel.setText("Weekly Sales Summary");
            loadWeeklySales();
        } else if (src == monthlyBtn) {
            titleLabel.setText("Custom Date Range Summary");
        } else if (src == refreshBtn) {
            titleLabel.setText("Restaurant Sales Summary (Cleared)");
            model.setRowCount(0);
        }
        if(e.getSource().equals(backbtn)) {
        	admin_page ap = new admin_page();
			ap.setTitle("Admin page");
			ap.setSize(1700, 900);
			ap.setVisible(true);
        	
        }
    }

//    public static void main(String[] args) {
//        SwingUtilities.invokeLater(() -> new daily_tally_page().setVisible(true));
//    }
}
