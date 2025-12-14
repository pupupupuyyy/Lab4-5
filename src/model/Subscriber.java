package model;

import java.util.ArrayList;
import java.util.List;

public class Subscriber {
    private String fullName;
    private String contractNo;
    private Tariff tariff;
    private List<TrafficRecord> records = new ArrayList<>();
    private CostStrategy costStrategy;

    public Subscriber(String fullName, String contractNo, Tariff tariff, CostStrategy costStrategy) {
        this.fullName = fullName;
        this.contractNo = contractNo;
        this.tariff = tariff;
        this.costStrategy = costStrategy;
    }

    public String getFullName() {
        return fullName;
    }

    public String getContractNo() {
        return contractNo;
    }

    public Tariff getTariff() {
        return tariff;
    }

    public void setTariff(Tariff tariff) {
        this.tariff = tariff;
    }

    public CostStrategy getCostStrategy() {
        return costStrategy;
    }

    public void setCostStrategy(CostStrategy costStrategy) {
        this.costStrategy = costStrategy;
    }

    public List<TrafficRecord> getRecords() {
        return records;
    }

    public void addTraffic(double gb, String date) {
        double cost = costStrategy.calculateCost(gb, tariff);
        records.add(new TrafficRecord(gb, cost, date));
    }

    public double getTotalCost() {
        double sum = 0;
        for (TrafficRecord tr : records) {
            sum += tr.getCost();
        }
        return sum;
    }

    @Override
    public String toString() {
        return "Абонент: " + fullName + ", договор: " + contractNo + ", тариф: " + tariff;
    }
}
