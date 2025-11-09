package com.example.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import java.util.List;

public class HomePage extends BasePage {

    private final By flightsTab = By.cssSelector("a[href*='/flights'], a[href*='flights']");
    private final By fromCityBox = By.id("fromCity");

    public HomePage(WebDriver driver) { super(driver); }

    public void goToFlights() {
        try {
            tryCloseOverlay();
            By locator = flightsTab;
            wait.until(ExpectedConditions.presenceOfElementLocated(locator));
            WebElement el = driver.findElement(locator);
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", el);
            try { el.click(); } catch (ElementClickInterceptedException ex) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
            }
            try {
                wait.until(ExpectedConditions.or(
                        ExpectedConditions.visibilityOfElementLocated(fromCityBox),
                        ExpectedConditions.urlContains("/flights")
                ));
            } catch (TimeoutException te) {
                try { Thread.sleep(700); } catch (InterruptedException ignored) {}
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to navigate to Flights: " + e.getMessage(), e);
        }
    }

    private void tryCloseOverlay() {
        try {
            By[] closers = new By[]{
                    By.cssSelector("button[aria-label*='Close'], button[class*='close'], .close"),
                    By.cssSelector("a[class*='loginClose'], .loginClose"),
                    By.cssSelector(".we-cookies__accept-btn, button.cookieClose, .cookieClose"),
                    By.xpath("//button[contains(text(),'OK') or contains(text(),'Ok') or contains(text(),'Accept')]")
            };
            for (By b : closers) {
                List<WebElement> els = driver.findElements(b);
                for (WebElement e : els) {
                    try {
                        if (e.isDisplayed()) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", e);
                            Thread.sleep(300);
                        }
                    } catch (Exception ignored) { }
                }
            }
        } catch (Exception ignored) { }
    }
}
