package com.example.pages;

import org.openqa.selenium.*;
import java.util.*;
import java.util.regex.*;

public class ResultsPage extends BasePage {

    public ResultsPage(WebDriver driver) {
        super(driver);
    }

    public static class FlightInfo {
        public final String airline;
        public final String depart;
        public final String arrive;
        public final int price;
        public final String rawText;

        public FlightInfo(String airline, String depart, String arrive, int price, String rawText) {
            this.airline = airline;
            this.depart = depart;
            this.arrive = arrive;
            this.price = price;
            this.rawText = rawText;
        }

        @Override
        public String toString() {
            return "Airline: " + airline + ", depart: " + depart + ", arrive: " + arrive + ", price: " + price + "\nRaw: " + rawText;
        }
    }

    public List<FlightInfo> getFlightsFromResults() {
        List<FlightInfo> out = new ArrayList<>();

        // identify candidate flight card selectors (MakeMyTrip and generic)
        List<By> cardSelectors = Arrays.asList(
            By.cssSelector("div[data-cy='flightCard']"),
            By.cssSelector(".listingCard"),
            By.cssSelector(".fli-list .fli-listing, .fli-list .fli-listing__item"),
            By.cssSelector(".flightItem"),
            By.cssSelector(".resultCard")
        );

        List<WebElement> cards = new ArrayList<>();
        for (By s : cardSelectors) {
            try {
                List<WebElement> found = driver.findElements(s);
                if (found != null && !found.isEmpty()) {
                    for (WebElement f : found) if (f.isDisplayed()) cards.add(f);
                    if (!cards.isEmpty()) break;
                }
            } catch (Exception ignored) {}
        }

        // fallback: any element that looks like a price listing
        if (cards.isEmpty()) {
            try {
                List<WebElement> priceEls = driver.findElements(By.xpath("//div[contains(.,'₹') or contains(.,'INR') or contains(.,'Rs')]"));
                for (WebElement p : priceEls) {
                    WebElement parent = p;
                    for (int i=0;i<3;i++) {
                        parent = parent.findElement(By.xpath(".."));
                        if (parent == null) break;
                    }
                    if (parent != null) cards.add(parent);
                }
            } catch (Exception ignored) {}
        }

        // parse each card for airline, times and price
        Pattern pricePattern = Pattern.compile("[₹Rs\\s]*([0-9,]+)");
        for (WebElement c : cards) {
            try {
                String txt = c.getText();
                if (txt == null || txt.trim().isEmpty()) continue;

                // find price
                Matcher m = pricePattern.matcher(txt.replaceAll("\u00A0"," "));
                int priceInt = Integer.MAX_VALUE;
                if (m.find()) {
                    String pstr = m.group(1).replaceAll("[,\\s]", "");
                    try { priceInt = Integer.parseInt(pstr); } catch (Exception ex) { priceInt = Integer.MAX_VALUE; }
                }

                // airline heuristic: first short token lines often contain airline name
                String airline = "";
                try {
                    List<WebElement> possible = c.findElements(By.cssSelector(".airline, .airlines, .airlineName, .airlineNameTxt, .airlineNameSpan"));
                    for (WebElement el : possible) {
                        String v = el.getText();
                        if (v != null && v.length() > 1) { airline = v.trim(); break;}
                    }
                } catch (Exception ignored) {}

                if (airline.isEmpty()) {
                    // try first line of text
                    String[] lines = txt.split("\\r?\\n");
                    if (lines.length > 0) airline = lines[0].trim();
                }

                // depart/arrive heuristics: look for time patterns
                String depart = "";
                String arrive = "";
                try {
                    Matcher t1 = Pattern.compile("\\b(\\d{1,2}:\\d{2}\\s?(AM|PM|am|pm)?)\\b").matcher(txt);
                    if (t1.find()) depart = t1.group(1);
                    if (t1.find()) arrive = t1.group(1);
                } catch (Exception ignored) {}

                out.add(new FlightInfo(airline, depart, arrive, priceInt == Integer.MAX_VALUE ? -1 : priceInt, txt));
            } catch (Exception ignored) {}
        }

        // sort by price (unknown prices last)
        out.sort(Comparator.comparingInt(fi -> fi.price == -1 ? Integer.MAX_VALUE : fi.price));

        return out;
    }
}
