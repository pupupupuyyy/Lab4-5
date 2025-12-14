package model;

public class NormalCostStrategy implements CostStrategy {
    @Override
    public double calculateCost(double value, Tariff tariff) {
        return value * tariff.getPricePerGb();
    }
}
