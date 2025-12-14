package model;

public class DiscountCostStrategy implements CostStrategy {
    @Override
    public double calculateCost(double value, Tariff tariff) {
        double base = value * tariff.getPricePerGb();
        return base * 0.8;
    }
}

