package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Database {
    private Connection connection;

    // НАСТРОЙКИ: Проверь порт (5433) и пароль (123)
    private final String url = "jdbc:postgresql://localhost:5433/operator_db";
    private final String user = "postgres";
    private final String password = "123";

    public void connect() throws SQLException {
        connection = DriverManager.getConnection(url, user, password);
        createTables();
    }

    private void createTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            // Таблица тарифов
            stmt.execute("CREATE TABLE IF NOT EXISTS tariffs (" +
                    "id SERIAL PRIMARY KEY, " +
                    "name TEXT, " +
                    "price DOUBLE PRECISION, " +
                    "type TEXT)");

            // Таблица абонентов
            stmt.execute("CREATE TABLE IF NOT EXISTS subscribers (" +
                    "id SERIAL PRIMARY KEY, " +
                    "fio TEXT, " +
                    "contract TEXT UNIQUE, " +
                    "tariff_name TEXT, " +
                    "strategy TEXT)");

            // Таблица трафика
            stmt.execute("CREATE TABLE IF NOT EXISTS traffic (" +
                    "id SERIAL PRIMARY KEY, " +
                    "contract_no TEXT, " +
                    "gb DOUBLE PRECISION, " +
                    "date_str TEXT, " +
                    "cost DOUBLE PRECISION)");
        }
    }

    public void clearAllData() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            // Очищаем таблицы (TRUNCATE быстрее DELETE)
            stmt.execute("TRUNCATE TABLE traffic, subscribers, tariffs RESTART IDENTITY");
        }
    }

    // --- ТАРИФЫ ---
    public void addTariff(Tariff t) throws SQLException {
        String sql = "INSERT INTO tariffs(name, price, type) VALUES(?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, t.getName());
            pstmt.setDouble(2, t.getPricePerGb());
            pstmt.setString(3, t.getType().name());
            pstmt.executeUpdate();
        }
    }

    public List<Tariff> loadTariffs() throws SQLException {
        List<Tariff> list = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM tariffs")) {
            while (rs.next()) {
                list.add(new Tariff(
                        rs.getString("name"),
                        rs.getDouble("price"),
                        ServiceType.valueOf(rs.getString("type"))
                ));
            }
        }
        return list;
    }

    // --- АБОНЕНТЫ ---
    public void addSubscriber(Subscriber s) throws SQLException {
        String sql = "INSERT INTO subscribers(fio, contract, tariff_name, strategy) VALUES(?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, s.getFullName());
            pstmt.setString(2, s.getContractNo());
            pstmt.setString(3, s.getTariff().getName());
            String strategy = (s.getCostStrategy() instanceof DiscountCostStrategy) ? "DISCOUNT" : "NORMAL";
            pstmt.setString(4, strategy);
            pstmt.executeUpdate();
        }
        // Если при импорте у абонента уже была история трафика, сохраняем её
        for (TrafficRecord tr : s.getRecords()) {
            addTraffic(s.getContractNo(), tr);
        }
    }

    public void removeSubscriber(String contractNo) throws SQLException {
        // Сначала удаляем трафик, потом абонента
        try (PreparedStatement pstmt = connection.prepareStatement("DELETE FROM traffic WHERE contract_no = ?")) {
            pstmt.setString(1, contractNo);
            pstmt.executeUpdate();
        }
        try (PreparedStatement pstmt = connection.prepareStatement("DELETE FROM subscribers WHERE contract = ?")) {
            pstmt.setString(1, contractNo);
            pstmt.executeUpdate();
        }
    }

    public void updateSubscriber(Subscriber s) throws SQLException {
        String sql = "UPDATE subscribers SET fio = ?, tariff_name = ?, strategy = ? WHERE contract = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, s.getFullName());
            pstmt.setString(2, s.getTariff().getName());
            String strategy = (s.getCostStrategy() instanceof DiscountCostStrategy) ? "DISCOUNT" : "NORMAL";
            pstmt.setString(3, strategy);
            pstmt.setString(4, s.getContractNo());
            pstmt.executeUpdate();
        }
    }

    public List<Subscriber> loadSubscribers(List<Tariff> availableTariffs) throws SQLException {
        List<Subscriber> list = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM subscribers")) {
            while (rs.next()) {
                String fio = rs.getString("fio");
                String contract = rs.getString("contract");
                String tariffName = rs.getString("tariff_name");
                String stratStr = rs.getString("strategy");

                Tariff t = availableTariffs.stream()
                        .filter(tar -> tar.getName().equals(tariffName))
                        .findFirst().orElse(null);

                // Если тарифа нет в базе, берем первый доступный (заглушка)
                if (t == null && !availableTariffs.isEmpty()) t = availableTariffs.get(0);

                if (t != null) {
                    CostStrategy strategy = "DISCOUNT".equals(stratStr) ? new DiscountCostStrategy() : new NormalCostStrategy();
                    list.add(new Subscriber(fio, contract, t, strategy));
                }
            }
        }
        // Подгружаем трафик
        for (Subscriber s : list) {
            loadTrafficForSubscriber(s);
        }
        return list;
    }

    // --- ТРАФИК ---
    public void addTraffic(String contractNo, TrafficRecord tr) throws SQLException {
        String sql = "INSERT INTO traffic(contract_no, gb, date_str, cost) VALUES(?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, contractNo);
            pstmt.setDouble(2, tr.getGb());
            pstmt.setString(3, tr.getDate());
            pstmt.setDouble(4, tr.getCost());
            pstmt.executeUpdate();
        }
    }

    private void loadTrafficForSubscriber(Subscriber s) throws SQLException {
        String sql = "SELECT * FROM traffic WHERE contract_no = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, s.getContractNo());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    // Добавляем напрямую в список (минуя логику пересчета, т.к. уже посчитано)
                    s.getRecords().add(new TrafficRecord(
                            rs.getDouble("gb"),
                            rs.getDouble("cost"),
                            rs.getString("date_str")
                    ));
                }
            }
        }
    }
}
