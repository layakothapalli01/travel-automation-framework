package com.example.tests;

import com.example.pages.*;
import com.example.utils.Config;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

public class FlightSearchTest {
    private WebDriver driver;
    private BasePage base;

    @BeforeClass
    public void setup() {
        driver = BasePage.createDriver();
        base = new BasePage(driver);
    }

    @Test(description = "E2E: Search flights, print cheapest and second cheapest, open new tab and go to Google")
    public void searchFlightsAndPrintCheapest() {
        base.openUrl("https://www.makemytrip.com/flights/");

        // --- DEBUG BLOCK: right after opening the URL ---
        System.out.println("=== DEBUG: START ===");
        System.out.println("Title: " + driver.getTitle());
        System.out.println("Current URL: " + driver.getCurrentUrl());
        try {
            // save screenshot to project root
            java.io.File srcFile = ((org.openqa.selenium.TakesScreenshot) driver).getScreenshotAs(org.openqa.selenium.OutputType.FILE);
            java.nio.file.Path dest = java.nio.file.Paths.get("last_screen.png");
            java.nio.file.Files.copy(srcFile.toPath(), dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Saved screenshot: " + dest.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("Screenshot failed: " + e.getMessage());
        }
        try {
            String html = driver.getPageSource();
            System.out.println("PAGE SNIPPET (first 800 chars):\n" + (html.length() > 800 ? html.substring(0,800) : html));
        } catch (Exception e) {
            System.out.println("Page source failed: " + e.getMessage());
        }
        System.out.println("=== DEBUG: END ===");
        // --- end debug block ---

        FlightsPage flights = new FlightsPage(driver);
        flights.enterSource("Bengaluru");
        flights.enterDestination("Delhi");
        flights.selectDateNextMonth(Config.DEFAULT_DAY_NEXT_MONTH);

     // ---- robust search click + JSON-detection + retry (improved) ----
        try {
            // (A) find visible search button
            By searchSelectors = By.cssSelector(
                "a.primaryBtn.font24.latoBold.widgetSearchBtn, button[data-cy='search'], a[class*='submit'], #search_button"
            );
            WebElement searchBtn = null;
            for (WebElement c : driver.findElements(searchSelectors)) {
                try { if (c.isDisplayed()) { searchBtn = c; break; } } catch (Exception ignored) {}
            }

            // fallback: any anchor/button with text 'Search' (case-insensitive)
            if (searchBtn == null) {
                List<WebElement> textBtns = driver.findElements(
                    By.xpath("//a[contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'search')] | //button[contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), 'search')]")
                );
                for (WebElement t : textBtns) { try { if (t.isDisplayed()) { searchBtn = t; break; } } catch (Exception ignored) {} }
            }

            // (B) real user-like click
            if (searchBtn != null) {
                new org.openqa.selenium.interactions.Actions(driver)
                    .moveToElement(searchBtn)
                    .pause(java.time.Duration.ofMillis(200))
                    .click()
                    .perform();
            } else {
                // fallback JS click on common selector
                ((JavascriptExecutor) driver).executeScript(
                    "var s = document.querySelector('a.primaryBtn.font24.latoBold.widgetSearchBtn, button[data-cy=\"search\"], a[class*=\"submit\"], #search_button'); if(s) s.click();"
                );
            }

            // (C) brief wait for navigation/render
            WebDriverWait wait = new WebDriverWait(driver, java.time.Duration.ofSeconds(20));
            try {
                wait.until(org.openqa.selenium.support.ui.ExpectedConditions.or(
                    org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/flight/search"),
                    org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem"))
                ));
            } catch (Exception ignore) {}

            // (D) detect if page shows JSON/pretty-print (common MMT behavior)
            Thread.sleep(700);
            String page = driver.getPageSource();
            String lower = page == null ? "" : page.toLowerCase();
            boolean looksLikeJson = page != null && (page.trim().startsWith("{") || page.trim().startsWith("[")
                    || lower.contains("pretty-print") || lower.contains("200-ok") || lower.contains("<pre>"));

            if (looksLikeJson) {
                // save debug artifacts
                try {
                    java.nio.file.Files.write(java.nio.file.Paths.get("results_page_debug.json"), page.getBytes());
                } catch (Exception ioe) { System.out.println("Could not write results_page_debug.json: " + ioe.getMessage()); }
                try {
                    java.io.File src = ((org.openqa.selenium.TakesScreenshot) driver).getScreenshotAs(org.openqa.selenium.OutputType.FILE);
                    java.nio.file.Files.copy(src.toPath(), java.nio.file.Paths.get("results_page_debug.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception se) { System.out.println("Could not save results screenshot: " + se.getMessage()); }

                System.out.println("Detected API/JSON response (pretty-print). Will retry UI approach (back + dispatched click).");

                // try navigate back and re-dispatch click event (some flows return JSON due to direct navigation)
                try { driver.navigate().back(); Thread.sleep(700); } catch (Exception ignored) {}

                try {
                    ((JavascriptExecutor) driver).executeScript(
                        "var s = document.querySelector('a.primaryBtn.font24.latoBold.widgetSearchBtn, button[data-cy=\"search\"], a[class*=\"submit\"], #search_button');" +
                        "if(s){ var ev = new MouseEvent('click', {bubbles: true, cancelable: true, view: window}); s.dispatchEvent(ev); }");
                    Thread.sleep(1200);
                } catch (Exception ignored) {}

                // wait again briefly for DOM results
                try {
                    WebDriverWait w2 = new WebDriverWait(driver, java.time.Duration.ofSeconds(10));
                    w2.until(org.openqa.selenium.support.ui.ExpectedConditions.or(
                        org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem")),
                        org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/flight/search")
                    ));
                } catch (Exception ignored) {}

                // check again
                page = driver.getPageSource();
                lower = page == null ? "" : page.toLowerCase();
                looksLikeJson = page != null && (page.trim().startsWith("{") || page.trim().startsWith("[")
                        || lower.contains("pretty-print") || lower.contains("200-ok") || lower.contains("<pre>"));

                if (looksLikeJson) {
                    System.out.println("Still JSON after retry. Attempting fallback: open search UI URL constructed from city names.");

                    // Small IATA map for common cities (extend as needed)
                    java.util.Map<String, String> iata = new java.util.HashMap<>();
                    iata.put("bengaluru", "BLR"); iata.put("bangalore", "BLR"); iata.put("delhi", "DEL");
                    iata.put("mumbai", "BOM"); iata.put("chennai", "MAA"); iata.put("kolkata", "CCU");
                    iata.put("hyderabad", "HYD"); iata.put("goa", "GOI");

                    // If you have the actual source/dest strings available in variables, replace these defaults
                    String srcCity = "Bengaluru";
                    String dstCity = "Delhi";

                    String srcCode = iata.getOrDefault(srcCity.toLowerCase(), "BLR");
                    String dstCode = iata.getOrDefault(dstCity.toLowerCase(), "DEL");

                    java.time.LocalDate target = java.time.LocalDate.now().plusMonths(1).withDayOfMonth(com.example.utils.Config.DEFAULT_DAY_NEXT_MONTH);
                    String mm = String.format("%02d", target.getMonthValue());
                    String dd = String.format("%02d", target.getDayOfMonth());
                    String yyyy = String.valueOf(target.getYear());

                    String itinerary = srcCode + "-" + dstCode + "-" + mm + "/" + dd + "/" + yyyy;
                    String fallbackUrl = "https://www.makemytrip.com/flight/search?itinerary=" + itinerary +
                            "&tripType=O&paxType=A-1_C-0_I-0&intl=false&cabinClass=E&lang=eng";

                    System.out.println("Opening fallback UI search URL: " + fallbackUrl);
                    driver.get(fallbackUrl);

                    try {
                        WebDriverWait w3 = new WebDriverWait(driver, java.time.Duration.ofSeconds(25));
                        w3.until(org.openqa.selenium.support.ui.ExpectedConditions.or(
                            org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem")),
                            org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/flight/search")
                        ));
                    } catch (Exception ignored) {}
                }
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.out.println("Search click/retry experienced an error: " + e.getMessage());
            System.out.println("Current URL: " + driver.getCurrentUrl());
            throw new RuntimeException(e);
        }
        // -----------------------------------------------------------------------------------------


        // --- wait for results to appear (more robust) ---
        WebDriverWait waitResults = new WebDriverWait(driver, java.time.Duration.ofSeconds(40));
        
        try {
            waitResults.until(org.openqa.selenium.support.ui.ExpectedConditions.or(
                org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem")),
                org.openqa.selenium.support.ui.ExpectedConditions.presenceOfElementLocated(By.cssSelector(".listingCard, .fli-list"))
            ));
        } catch (Exception ignored) {
            System.out.println("Wait for results timed out - will still try to parse whatever is present.");
        }

        ResultsPage results = new ResultsPage(driver);
        List<ResultsPage.FlightInfo> flightsList = results.getFlightsFromResults();

        if (flightsList == null || flightsList.isEmpty()) {
            System.out.println("No flights found — update locators for the site under test. See results_page_debug.png if created.");
            Assert.fail("No flight results parsed.");
        }

        // defensive: sort by numeric price extracted from each FlightInfo
        flightsList.sort((a, b) -> Integer.compare(
            extractPriceFromFlightInfo(a),
            extractPriceFromFlightInfo(b)
        ));

        System.out.println("Found " + flightsList.size() + " flights (first page).");

        // print cheapest and second cheapest with price info
        ResultsPage.FlightInfo cheapest = flightsList.get(0);
        System.out.println("=== Cheapest flight ===");
        System.out.println(cheapest);
        System.out.println("Price (parsed): " + extractPriceFromFlightInfo(cheapest));

        if (flightsList.size() >= 2) {
            ResultsPage.FlightInfo second = flightsList.get(1);
            System.out.println("=== Second cheapest flight ===");
            System.out.println(second);
            System.out.println("Price (parsed): " + extractPriceFromFlightInfo(second));
        } else {
            System.out.println("Only one flight available on results page.");
        }

    }
    
    private int extractPriceFromFlightInfo(Object flightInfo) {
        if (flightInfo == null) return Integer.MAX_VALUE;
        try {
            // 1) Try to call getPrice() if present
            java.lang.reflect.Method m = flightInfo.getClass().getMethod("getPrice");
            Object val = m.invoke(flightInfo);
            if (val instanceof Number) return ((Number) val).intValue();
            if (val instanceof String) {
                String s = ((String) val).replaceAll("[^0-9]", "");
                if (!s.isEmpty()) return Integer.parseInt(s);
            }
        } catch (NoSuchMethodException ignored) {
            // no getPrice() method, fallback to parsing toString()
        } catch (Exception e) {
            System.out.println("Warning: failed to call getPrice(): " + e.getMessage());
        }

        // 2) Fallback: extract first sensible integer (possibly with commas) from toString()
        String txt = flightInfo.toString();
        if (txt == null) return Integer.MAX_VALUE;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{1,3}(?:,\\d{3})*)").matcher(txt);
        while (m.find()) {
            String num = m.group(1).replaceAll(",", "");
            try {
                int parsed = Integer.parseInt(num);
                // Heuristic: return the first positive non-zero number (likely price)
                if (parsed > 0) return parsed;
            } catch (NumberFormatException ignored) {}
        }

        // 3) If nothing found, return very large price so it sorts last
        return Integer.MAX_VALUE;
    }


    @AfterClass
    public void tearDown() {
        base.quit();
    }
}