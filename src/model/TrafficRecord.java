package model;

public class TrafficRecord {
    private double gb;
    private double cost;
    private String date;

    public TrafficRecord(double gb, double cost, String date) {
        this.gb = gb;
        this.cost = cost;
        this.date = date;
    }

    public double getGb() {
        return gb;
    }

    public double getCost() {
        return cost;
    }

    public String getDate() {
        return date;
    }

    @Override
    public String toString() {
        return "[" + date + "] " + gb + " ГБ, " + cost + " руб.";
    }
}

