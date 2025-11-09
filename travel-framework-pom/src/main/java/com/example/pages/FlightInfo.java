package com.example.pages;

// helper FlightInfo - keep in ResultsPage or separate file
public  class FlightInfo {
    public final String airline;
    public final String depart;
    public final String price;
    public FlightInfo(String airline, String depart, String price) {
        this.airline = airline == null ? "" : airline.trim();
        this.depart = depart == null ? "" : depart.trim();
        this.price = price == null ? "" : price.trim();
    }
    @Override public String toString() {
        return "Airline: " + airline + " | Depart: " + depart + " | Price: " + price;
    }
}