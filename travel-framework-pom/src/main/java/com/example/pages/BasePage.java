package com.example.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedConditions;
import java.time.Duration;
import java.util.*;

public class BasePage {
    protected WebDriver driver;
    protected WebDriverWait wait;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    public static WebDriver createDriver() {
        try {
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            // options.addArguments("--headless=new"); // uncomment for headless
            options.addArguments("--disable-gpu");
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");

            ChromeDriver chrome = new ChromeDriver(options);
            chrome.manage().window().maximize();
            chrome.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
            chrome.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
            return chrome;
        } catch (Exception e) {
            System.err.println("ERROR creating driver: " + e.getMessage());
            throw e;
        }
    }

    public void openUrl(String url) {
        if (driver == null) throw new IllegalStateException("Driver is null.");
        driver.get(url);
    }

    public void openNewTabAndSwitch(String url) {
        ((JavascriptExecutor) driver).executeScript("window.open('about:blank','_blank');");
        List<String> tabs = new ArrayList<>(driver.getWindowHandles());
        driver.switchTo().window(tabs.get(tabs.size() - 1));
        driver.get(url);
    }

    public void switchToTab(int index) {
        List<String> tabs = new ArrayList<>(driver.getWindowHandles());
        if (index < 0 || index >= tabs.size()) throw new IllegalArgumentException("Invalid tab index");
        driver.switchTo().window(tabs.get(index));
    }

    public void quit() {
        try { if (driver != null) driver.quit(); } catch (Exception e) { /* ignore */ }
    }

    protected WebElement waitForVisible(By locator, long timeoutSeconds) {
        WebDriverWait w = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        return w.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }
    protected void safeClick(By locator, long timeoutSeconds) {
        try {
            WebElement el = new WebDriverWait(driver, java.time.Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(locator));
            new WebDriverWait(driver, java.time.Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.elementToBeClickable(locator));

            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", el);

            try {
                el.click();
                return;
            } catch (ElementClickInterceptedException e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
            }
        } catch (TimeoutException te) {
            List<WebElement> elements = driver.findElements(locator);
            if (!elements.isEmpty()) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", elements.get(0));
            } else {
                throw te;
            }
        }
    }

}

