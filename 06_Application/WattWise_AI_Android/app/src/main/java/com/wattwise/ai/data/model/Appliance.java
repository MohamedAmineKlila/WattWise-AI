package com.wattwise.ai.data.model;

/**
 * An electrical appliance inside a room.
 *
 * Two ways to estimate its monthly consumption (kWh):
 *
 *  1. Constant power (default):
 *       kWh/month = powerWatts x hoursPerDay x daysPerMonth / 1000
 *
 *  2. Label-based (for appliances such as refrigerators that cycle on/off):
 *       kWh/month = labelKwhPerDay x daysPerMonth
 *     (labelKwhPerDay is read from the appliance label, e.g. "0.95 kWh/24h")
 */
public class Appliance {
    private long id;
    private long roomId;
    private String name;
    private String brand = "";
    private String model = "";
    private String category = "";
    private double powerWatts;
    private double voltage;
    private double current;
    private double frequency;
    private String purchaseDate = "";
    private String condition = "";
    private double hoursPerDay;
    private double daysPerMonth = 30.0;
    private boolean useLabelConsumption;
    private double labelKwhPerDay;

    public Appliance() {
    }

    public Appliance(long roomId, String name, double powerWatts, double hoursPerDay) {
        this.roomId = roomId;
        this.name = name;
        this.powerWatts = powerWatts;
        this.hoursPerDay = hoursPerDay;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRoomId() {
        return roomId;
    }

    public void setRoomId(long roomId) {
        this.roomId = roomId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getPowerWatts() {
        return powerWatts;
    }

    public void setPowerWatts(double powerWatts) {
        this.powerWatts = powerWatts;
    }

    public double getVoltage() {
        return voltage;
    }

    public void setVoltage(double voltage) {
        this.voltage = voltage;
    }

    public double getCurrent() {
        return current;
    }

    public void setCurrent(double current) {
        this.current = current;
    }

    public double getFrequency() {
        return frequency;
    }

    public void setFrequency(double frequency) {
        this.frequency = frequency;
    }

    public String getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(String purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public double getHoursPerDay() {
        return hoursPerDay;
    }

    public void setHoursPerDay(double hoursPerDay) {
        this.hoursPerDay = hoursPerDay;
    }

    public double getDaysPerMonth() {
        return daysPerMonth;
    }

    public void setDaysPerMonth(double daysPerMonth) {
        this.daysPerMonth = daysPerMonth;
    }

    public boolean isUseLabelConsumption() {
        return useLabelConsumption;
    }

    public void setUseLabelConsumption(boolean useLabelConsumption) {
        this.useLabelConsumption = useLabelConsumption;
    }

    public double getLabelKwhPerDay() {
        return labelKwhPerDay;
    }

    public void setLabelKwhPerDay(double labelKwhPerDay) {
        this.labelKwhPerDay = labelKwhPerDay;
    }
}
