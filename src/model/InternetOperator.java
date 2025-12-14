package model;

import java.io.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InternetOperator {

    private static InternetOperator instance;

    private List<Subscriber> subscribers = new ArrayList<>();
    private List<Tariff> tariffs = new ArrayList<>();
    private Database db;

    private InternetOperator() {
        db = new Database();
        try {
            db.connect();
            System.out.println("БД подключена!");
            // При старте приложения загружаем всё из БД
            tariffs = db.loadTariffs();
            subscribers = db.loadSubscribers(tariffs);
        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Ошибка БД: " + e.getMessage());
        }
    }

    public static InternetOperator getInstance() {
        if (instance == null) {
            instance = new InternetOperator();
        }
        return instance;
    }

    public List<Subscriber> getSubscribers() { return subscribers; }
    public List<Tariff> getTariffs() { return tariffs; }

    // --- Методы с синхронизацией в БД ---

    public void addTariff(Tariff t) {
        tariffs.add(t);
        try { db.addTariff(t); } catch (SQLException e) { e.printStackTrace(); }
    }

    public void addSubscriber(Subscriber s) {
        subscribers.add(s);
        try { db.addSubscriber(s); } catch (SQLException e) { e.printStackTrace(); }
    }

    public void removeSubscriber(Subscriber s) {
        subscribers.remove(s);
        try { db.removeSubscriber(s.getContractNo()); } catch (SQLException e) { e.printStackTrace(); }
    }

    public void updateSubscriberInDb(Subscriber s) {
        try { db.updateSubscriber(s); } catch (SQLException e) { e.printStackTrace(); }
    }

    public void addTrafficToSubscriber(Subscriber s, double gb, String date) {
        s.addTraffic(gb, date); // добавляем в память
        // берем последнюю запись и пишем в БД
        TrafficRecord last = s.getRecords().get(s.getRecords().size() - 1);
        try { db.addTraffic(s.getContractNo(), last); } catch (SQLException e) { e.printStackTrace(); }
    }

    // --- Расчеты ---
    public Subscriber findMaxCostSubscriber() {
        Subscriber max = null;
        double maxCost = 0;
        for (Subscriber s : subscribers) {
            double cost = s.getTotalCost();
            if (cost > maxCost) { maxCost = cost; max = s; }
        }
        return max;
    }

    public double getTotalTrafficCost() {
        double sum = 0;
        for (Subscriber s : subscribers) sum += s.getTotalCost();
        return sum;
    }

    // --- 2. Сохранение из БД в Файл (Экспорт) ---
    public void saveFromDbToFile(File file) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("#TARIFFS");
            for (Tariff t : tariffs) {
                out.println(t.getName() + ";" + t.getPricePerGb() + ";" + t.getType());
            }
            out.println("#SUBSCRIBERS");
            for (Subscriber s : subscribers) {
                String strategy = (s.getCostStrategy() instanceof DiscountCostStrategy) ? "DISCOUNT" : "NORMAL";
                out.println("SUB;" + s.getFullName() + ";" + s.getContractNo() + ";" + s.getTariff().getName() + ";" + strategy);
                for (TrafficRecord tr : s.getRecords()) {
                    out.println("TR;" + s.getContractNo() + ";" + tr.getGb() + ";" + tr.getDate() + ";" + tr.getCost());
                }
            }
        }
    }

    // --- 3. Загрузка из Файла в БД (Импорт) ---
    public void loadFromFileToDb(File file) throws IOException, SQLException {
        // Чистим БД и память перед импортом
        db.clearAllData();
        subscribers.clear();
        tariffs.clear();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean inTariffs = false;
            boolean inSubs = false;

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.equals("#TARIFFS")) { inTariffs = true; inSubs = false; continue; }
                if (line.equals("#SUBSCRIBERS")) { inTariffs = false; inSubs = true; continue; }

                if (inTariffs) {
                    String[] parts = line.split(";");
                    if (parts.length < 3) continue;
                    addTariff(new Tariff(parts[0], Double.parseDouble(parts[1]), ServiceType.valueOf(parts[2])));
                } else if (inSubs) {
                    if (line.startsWith("SUB;")) {
                        String[] parts = line.split(";");
                        String fio = parts[1];
                        String contract = parts[2];
                        String tariffName = parts[3];
                        String strat = parts[4];

                        Tariff t = tariffs.stream().filter(tr -> tr.getName().equals(tariffName)).findFirst().orElse(null);
                        if (t == null && !tariffs.isEmpty()) t = tariffs.get(0);

                        if (t != null) {
                            CostStrategy cs = "DISCOUNT".equals(strat) ? new DiscountCostStrategy() : new NormalCostStrategy();
                            addSubscriber(new Subscriber(fio, contract, t, cs));
                        }
                    } else if (line.startsWith("TR;")) {
                        String[] parts = line.split(";");
                        String contract = parts[1];
                        double gb = Double.parseDouble(parts[2]);
                        String date = parts[3];

                        Subscriber s = subscribers.stream().filter(sub -> sub.getContractNo().equals(contract)).findFirst().orElse(null);
                        if (s != null) addTrafficToSubscriber(s, gb, date);
                    }
                }
            }
        }
    }
}
