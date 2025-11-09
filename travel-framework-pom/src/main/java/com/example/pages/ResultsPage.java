package com.example.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.*;
import java.util.stream.Collectors;

public class ResultsPage extends BasePage {

    // Candidate selectors for flight cards on MakeMyTrip (tries multiple forms)
    private final By flightCards = By.cssSelector("div[data-cy='flightCard'], .listingCard, .makeFlex, .fli-listing, .fltHpy"); 
    private final By priceWithinCard = By.cssSelector(".actual-price, .priceSection .price, .price, .cost, .fli_price, .rupee");
    private final By airlineWithinCard = By.cssSelector(".airlineName, .airline, .airlineNameSpan, .operatedBy");
    private final By departWithinCard = By.cssSelector(".deptTime, .timing, .departure, .depart");
    private final By arriveWithinCard = By.cssSelector(".arrivalTime, .timing, .arrival, .arrive");

    public ResultsPage(WebDriver driver) {
        super(driver);
    }

    public static class FlightInfo {
        public String airline;
        public String depart;
        public String arrive;
        public double price;

        public FlightInfo(String title, String depart2, String price2) {
			// TODO Auto-generated constructor stub
		}

		@Override
        public String toString() {
            return String.format("Airline: %s | Price: %.2f | Depart: %s | Arrive: %s",
                    airline == null ? "-" : airline, price, depart == null ? "-" : depart, arrive == null ? "-" : arrive);
        }
    }

 // inside com.example.pages.ResultsPage
    public List<FlightInfo> getFlightsFromResults() {
        List<FlightInfo> out = new ArrayList<>();

        try {
            // quick DOM attempt: look for known flight card selectors
            List<WebElement> cards = driver.findElements(By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem"));
            if (cards != null && !cards.isEmpty()) {
                for (WebElement c : cards) {
                    try {
                        // adapt these child selectors to your site's structure
                        String title = "";
                        try { title = c.findElement(By.cssSelector(".airlineName, .airline, .airlineNameSpan")).getText(); } catch (Exception ignored) {}
                        String price = "";
                        try { price = c.findElement(By.cssSelector(".price, .actualPrice, .fli-price .price")).getText(); } catch (Exception ignored) {}
                        String depart = "";
                        try { depart = c.findElement(By.cssSelector(".depart-time, .dept-time, .time")).getText(); } catch (Exception ignored) {}
                        FlightInfo fi = new FlightInfo(title, depart, price);
                        out.add(fi);
                    } catch (Exception ignored) {}
                }
                // sort by numeric price if you want here (optional)
                return out;
            }

            // If here, no DOM flight cards found — detect JSON / pretty-print page
            String page = driver.getPageSource().trim();
            boolean looksLikeJson = false;
            if (page.startsWith("{") || page.startsWith("[") || page.toLowerCase().contains("pretty-print") || page.toLowerCase().contains("200-ok") || page.toLowerCase().contains("json")) {
                looksLikeJson = true;
            }

            if (looksLikeJson) {
                // save artifacts for debugging
                try {
                    java.nio.file.Files.write(java.nio.file.Paths.get("results_page_debug.json"), page.getBytes());
                } catch (Exception e) { System.out.println("Could not write results_page_debug.json: " + e.getMessage()); }
                try {
                    java.io.File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
                    java.nio.file.Files.copy(src.toPath(), java.nio.file.Paths.get("results_page_debug.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) { System.out.println("Could not save results screenshot: " + e.getMessage()); }

                System.out.println("Detected JSON/API response instead of UI results. Saved results_page_debug.json and results_page_debug.png.");
                return out; // empty list (caller will fail with helpful message)
            }

            // final fallback: nothing found
            return out;

        } catch (Exception e) {
            System.out.println("Error parsing results: " + e.getMessage());
            return out;
        }
    }

   


    // helper: find first matching element inside parent element (safe)
    private WebElement findFirstSafe(WebElement parent, By locator) {
        try {
            List<WebElement> els = parent.findElements(locator);
            if (els != null && !els.isEmpty()) {
                for (WebElement e : els) {
                    if (e.isDisplayed() && e.getText() != null && !e.getText().trim().isEmpty()) return e;
                }
                return els.get(0);
            }
        } catch (Exception ignored) {}
        return null;
    }
}
