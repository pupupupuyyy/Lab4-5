package model;

public class Tariff {
    private String name;
    private double pricePerGb;
    private ServiceType type;

    public Tariff(String name, double pricePerGb, ServiceType type) {
        this.name = name;
        this.pricePerGb = pricePerGb;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public double getPricePerGb() {
        return pricePerGb;
    }

    public ServiceType getType() {
        return type;
    }

    @Override
    public String toString() {
        return name + " (" + type + ", " + pricePerGb + " руб/ГБ)";
    }
}
