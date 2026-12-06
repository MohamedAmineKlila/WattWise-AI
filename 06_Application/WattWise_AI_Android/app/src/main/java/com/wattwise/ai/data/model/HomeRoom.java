package com.wattwise.ai.data.model;

/**
 * A room of the house (Kitchen, Bedroom, ...).
 * One room can contain many appliances.
 */
public class HomeRoom {
    private long id;
    private String name;

    public HomeRoom() {
    }

    public HomeRoom(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
