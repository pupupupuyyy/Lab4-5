package model;

public interface CostStrategy {
    double calculateCost(double value, Tariff tariff);
}

