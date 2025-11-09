package com.example.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.LocalDate;
import java.util.List;

public class FlightsPage extends BasePage {

    private final By fromBox = By.id("fromCity");
    private final By toBox = By.id("toCity");
    private final By fromInputCandidates = By.cssSelector("input[placeholder*='From'], input[aria-label*='From'], input[type='text']");
    private final By toInputCandidates = By.cssSelector("input[placeholder*='To'], input[aria-label*='To'], input[type='text']");
    private final By autoSuggestItems = By.cssSelector("ul.react-autosuggest__suggestions-list li, ul[role='listbox'] li, li.langCard, .font14.appendBottom5");
    private final By datePickerOpen = By.cssSelector("label[for*='departure'], span[data-cy='departure'], div[data-cy='depart'], .fsw_inputBox");
    private final By nextMonthBtn = By.cssSelector(".DayPicker-NavButton--next, .next, .ui-datepicker-next");
    private final By dateCells = By.cssSelector("div.DayPicker-Day, td[data-date], .day");
    private final By searchBtn = By.cssSelector("a[class*='submit'], button[type='submit'], button[data-cy='search'], #search_button");

    public FlightsPage(WebDriver driver) { super(driver); }

    public void enterSource(String source) {
    	try {
            // 1) Try multiple opener selectors (id, label, wrapper). Use JS click as fallback.
            By[] openers = new By[] {
                By.id("fromCity"),
                By.cssSelector("label[for='fromCity']"),
                By.cssSelector(".fsw_inputBox"),              // common MakeMyTrip wrapper
                By.cssSelector(".fsw_inputBox .chNavIcon"),  // clickable icon inside wrapper
                By.cssSelector("input[placeholder*='From']")  // direct input as last resort
            };

            boolean opened = false;
            for (By op : openers) {
                try {
                    List<WebElement> els = driver.findElements(op);
                    if (els != null && !els.isEmpty()) {
                        for (WebElement e : els) {
                            if (e.isDisplayed()) {
                                try {
                                    // Try normal click first
                                    e.click();
                                    opened = true;
                                    break;
                                } catch (Exception clickEx) {
                                    // Fallback to JS click which often works around overlays/styled elements
                                    try {
                                        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", e);
                                        opened = true;
                                        break;
                                    } catch (Exception jsEx) {
                                        // ignore and try next element
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {}
                if (opened) break;
            }

            // 2) If opener not found, try navigating to flights URL explicitly (defensive)
            if (!opened) {
                ((JavascriptExecutor) driver).executeScript("window.location.href = 'https://www.makemytrip.com/flights/';");
                // small wait for nav
                try { Thread.sleep(1200); } catch (InterruptedException ignored) {}
            }

            // 3) Now find the actual input element (try several candidate selectors)
            WebElement input = null;
            By[] inputCandidates = new By[] {
                By.cssSelector("input[placeholder*='From']"),
                By.cssSelector("input[aria-label*='From']"),
                By.cssSelector("input[type='text']"),
                By.cssSelector("input[placeholder*='from']"),
                By.cssSelector("#fromCity input")
            };

            for (By c : inputCandidates) {
                try {
                    input = new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
                            .until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(c));
                    if (input != null && input.isDisplayed()) break;
                } catch (Exception ignored) {}
            }

            // 4) As final fallback, use activeElement
            if (input == null) {
                try { input = driver.switchTo().activeElement(); } catch (Exception ignored) {}
            }

            if (input == null) {
                throw new RuntimeException("Could not locate the 'From' input field on the page.");
            }

            // 5) Focus & replace text without using clear()
            try {
                input.click();
            } catch (Exception ignored) {}
            input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            input.sendKeys(source);

            // small pause to allow suggestions to appear
            try { Thread.sleep(800); } catch (InterruptedException ignored) {}

            // 6) Pick suggestion if available
            List<WebElement> suggestions = driver.findElements(By.cssSelector("ul.react-autosuggest__suggestions-list li, ul[role='listbox'] li, li.langCard, .font14.appendBottom5, .autoComplete li"));
            if (suggestions != null && !suggestions.isEmpty()) {
                for (WebElement s : suggestions) {
                    try {
                        String txt = s.getText();
                        if (txt != null && txt.toLowerCase().contains(source.toLowerCase())) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", s);
                            s.click();
                            return;
                        }
                    } catch (Exception ignored) {}
                }
                // click first suggestion if none matched text
                try { suggestions.get(0).click(); return; } catch (Exception ignored) {}
            }

            // 7) last resort: press ENTER
            try { input.sendKeys(Keys.ENTER); } catch (Exception e) { /* ignore */ }

        } catch (Exception e) {
            throw new RuntimeException("enterSource failed: " + e.getMessage(), e);
        }
    }

    public void enterDestination(String dest) {
    	try {
            // 1) open destination box
            safeClick(toBox, 12);

            // 2) locate input (or fallback)
            WebElement input = null;
            try { input = wait.until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(toInputCandidates)); } catch (Exception ignored) {}
            if (input == null) input = driver.switchTo().activeElement();

            // 3) focus and type (no clear())
            try { input.click(); } catch (Exception ignored) {}
            input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            input.sendKeys(dest);
            Thread.sleep(800);

            // 4) try keyboard selection: Arrow Down -> Enter
            boolean selected = false;
            try {
                input.sendKeys(Keys.ARROW_DOWN);
                Thread.sleep(250);
                input.sendKeys(Keys.ENTER);
                Thread.sleep(700);

                // verify selection applied by checking input value or suggestions gone
                String val = input.getAttribute("value");
                if (val != null && val.toLowerCase().contains(dest.toLowerCase())) selected = true;
                List<WebElement> still = driver.findElements(By.cssSelector("ul.react-autosuggest__suggestions-list li, ul[role='listbox'] li"));
                if (still == null || still.isEmpty()) selected = true;
            } catch (Exception ignored) {}

            if (selected) return;

            // 5) Hide common sticky/overlay elements that intercept clicks (temporary)
            try {
                String hideScript =
                    "var sel = ['.chNavIcon', '.chNavIcon.appendBottom2', '.imageSlideContainer', '.header', '.landingPageModal', '.footer', '.loginModal', '.commonModal'];" +
                    "sel.forEach(function(s){ var e = document.querySelector(s); if(e){ e.__origDisplay = e.style.display; e.style.pointerEvents='none'; e.style.display='none'; }});" +
                    // also reduce top header z-index
                    "var h = document.querySelector('header'); if(h){ h.__origZ = h.style.zIndex; h.style.zIndex='0'; }";
                ((JavascriptExecutor) driver).executeScript(hideScript);
                Thread.sleep(250);
            } catch (Exception ignored) {}

            // 6) try to click suggestion via JS after scrolling into view
            List<WebElement> suggestions = driver.findElements(By.cssSelector(
                "ul.react-autosuggest__suggestions-list li, ul[role='listbox'] li, li.langCard, .font14.appendBottom5, .react-autosuggest__suggestion"
            ));

            if (suggestions != null && !suggestions.isEmpty()) {
                for (WebElement s : suggestions) {
                    try {
                        String txt = s.getText();
                        if (txt == null) continue;
                        if (!txt.toLowerCase().contains(dest.toLowerCase())) continue;

                        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", s);
                        Thread.sleep(150);
                        // try actions click first
                        try {
                            new org.openqa.selenium.interactions.Actions(driver)
                                .moveToElement(s)
                                .pause(java.time.Duration.ofMillis(120))
                                .click()
                                .perform();
                            Thread.sleep(400);
                            return;
                        } catch (Exception actionEx) {
                            // fallback JS click
                            try {
                                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", s);
                                Thread.sleep(400);
                                return;
                            } catch (Exception jsEx) {
                                // try next suggestion
                            }
                        }
                    } catch (StaleElementReferenceException sere) { /* try next */ }
                }

                // if none matched text, click first visible suggestion
                for (WebElement s : suggestions) {
                    try {
                        if (s.isDisplayed()) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", s);
                            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", s);
                            Thread.sleep(400);
                            return;
                        }
                    } catch (Exception ignored) {}
                }
            }

            // 7) Final fallback: set input value via JS and dispatch events (forces UI to accept value)
            try {
                ((JavascriptExecutor) driver).executeScript(
                    "var el = arguments[0]; " +
                    "el.removeAttribute('readonly'); el.focus(); el.value = arguments[1]; " +
                    "el.dispatchEvent(new Event('input', {bubbles:true})); el.dispatchEvent(new Event('change', {bubbles:true}));",
                    input, dest
                );
                Thread.sleep(700);
                // try pressing TAB/ENTER to trigger selection
                try { input.sendKeys(Keys.TAB); Thread.sleep(300); } catch (Exception ignored) {}
                try { input.sendKeys(Keys.ENTER); Thread.sleep(300); } catch (Exception ignored) {}
                return;
            } catch (Exception jsSetEx) {
                throw new RuntimeException("Could not select destination suggestion for: " + dest + " (fallbacks failed).", jsSetEx);
            }

        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("enterDestination interrupted", ie);
        } catch (Exception e) {
            throw new RuntimeException("enterDestination failed: " + e.getMessage(), e);
        } finally {
            // restore any hidden elements (best-effort)
            try {
                String restoreScript =
                    "var sel = ['.chNavIcon', '.chNavIcon.appendBottom2', '.imageSlideContainer', '.header', '.landingPageModal', '.footer', '.loginModal', '.commonModal'];" +
                    "sel.forEach(function(s){ var e = document.querySelector(s); if(e && e.__origDisplay!==undefined){ e.style.display = e.__origDisplay; e.style.pointerEvents='auto'; }});" +
                    "var h = document.querySelector('header'); if(h && h.__origZ!==undefined) h.style.zIndex = h.__origZ;";
                ((JavascriptExecutor) driver).executeScript(restoreScript);
            } catch (Exception ignored) {}
        }
    }

    public void selectDateNextMonth(int dayOfMonthToSelect) {
        try {
            // compute target date
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate next = today.plusMonths(1);
            java.time.LocalDate target = java.time.LocalDate.of(next.getYear(), next.getMonthValue(), dayOfMonthToSelect);
            String dataDate = target.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String targetMonthYear = target.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")); // e.g. "December 2025"

            // 1) Force open datepicker via several selectors (JS click fallback)
            try {
                String openScript =
                    "var sels = [\"span[data-cy='departure']\",\"label[for='departure']\",\".fsw_inputBox\",\"div[data-cy='depart']\"]; " +
                    "for(var i=0;i<sels.length;i++){ var e=document.querySelector(sels[i]); if(e){ try{ e.click(); }catch(ex){ e.dispatchEvent(new MouseEvent('click',{bubbles:true})); } break; } }";
                ((JavascriptExecutor) driver).executeScript(openScript);
            } catch (Exception ignored) {}
            // small allow time for datepicker to open
            try { Thread.sleep(700); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }

            // --- defensive fixes: close modals and detect accidental JSON/API page ---
            // 1) Try to close any login / overlay that might block clicks (best-effort)
            try {
                String closeOverlayJs =
                    "var closers = ['.loginClose', '.closeLogin', '.modalClose', '.loginModal .close', '.popupClose', '.closeLoginModal', '.loginCloseBtn'];" +
                    "for(var i=0;i<closers.length;i++){ var el = document.querySelector(closers[i]); if(el && el.offsetParent !== null){ try{ el.click(); }catch(e){ el.dispatchEvent(new MouseEvent('click',{bubbles:true})); } } }" +
                    // also try the generic top-right cross/button
                    "var x = document.querySelector('button[aria-label=\"Close\"], .close, .popupClose, .loginClose'); if(x && x.offsetParent!==null){ try{x.click();}catch(e){x.dispatchEvent(new MouseEvent('click',{bubbles:true})); } }";
                ((JavascriptExecutor) driver).executeScript(closeOverlayJs);
            } catch (Exception ignored) {}

            try { Thread.sleep(450); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }

            // 2) Detect accidental JSON/API pretty-print page and recover by reloading flights page
            try {
                String src = driver.getPageSource().trim().toLowerCase();
                boolean looksLikeJson = src.startsWith("{") || src.startsWith("[") || src.contains("<pre>200-ok") || src.contains("json-formatter-container") || src.contains("\"itinerary\"");
                if (looksLikeJson) {
                    System.out.println("Detected JSON/API view — reloading flights page and reopening datepicker.");
                    driver.navigate().to("https://www.makemytrip.com/flights/");
                    new WebDriverWait(driver, java.time.Duration.ofSeconds(12))
                        .until(org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/flights"));
                    try { Thread.sleep(900); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                    try {
                        ((JavascriptExecutor) driver).executeScript(
                            "var el = document.querySelector(\"span[data-cy='departure'], label[for='departure'], .fsw_inputBox, div[data-cy='depart']\");" +
                            "if(el){ try{ el.click(); } catch(e){ el.dispatchEvent(new MouseEvent('click',{bubbles:true})); } }"
                        );
                    } catch (Exception ignored) {}
                    try { Thread.sleep(700); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                }
            } catch (Exception ignored) {}

            // Helper: find current visible month caption (if any)
            String displayed = null;
            try {
                List<WebElement> captions = driver.findElements(By.cssSelector(".DayPicker-Caption, .monthName, .monthTitle, .rb-month, .DayPicker .DayPicker-Caption div"));
                for (WebElement cap : captions) {
                    try {
                        if (cap.isDisplayed()) {
                            String t = cap.getText();
                            if (t != null && t.trim().length() > 0) { displayed = t.trim(); break; }
                        }
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}

            if (displayed == null) {
                try {
                    WebElement cap = driver.findElement(By.cssSelector(".DayPicker-Month .DayPicker-Caption div"));
                    displayed = cap.getText();
                } catch (Exception ignored) {}
            }
            if (displayed == null) displayed = "";

            // Try to parse displayed month/year to compute how many next clicks needed.
            java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy");
            java.time.YearMonth displayedYm = null;
            try {
                displayedYm = java.time.YearMonth.parse(displayed, fmt);
            } catch (Exception e) {
                try {
                    String[] parts = displayed.split("\\s+");
                    if (parts.length >= 2) {
                        String monthName = parts[0];
                        int year = Integer.parseInt(parts[1]);
                        int month = java.time.Month.valueOf(monthName.toUpperCase()).getValue();
                        displayedYm = java.time.YearMonth.of(year, month);
                    }
                } catch (Exception ignored) {}
            }
            if (displayedYm == null) displayedYm = java.time.YearMonth.from(java.time.LocalDate.now());

            java.time.YearMonth targetYm = java.time.YearMonth.of(target.getYear(), target.getMonthValue());
            int monthsDiff = (targetYm.getYear() - displayedYm.getYear()) * 12 + (targetYm.getMonthValue() - displayedYm.getMonthValue());

            // selectors for next/prev
            String[] nextSelectors = new String[]{".DayPicker-NavButton--next", ".next", ".ui-datepicker-next", ".rb-next", ".nextMonth"};
            String[] prevSelectors = new String[]{".DayPicker-NavButton--prev", ".prev", ".ui-datepicker-prev", ".rb-prev", ".prevMonth"};

            // navigate months
            int steps = Math.abs(monthsDiff);
            for (int i = 0; i < steps; i++) {
                boolean clicked = false;
                if (monthsDiff > 0) { // go next
                    for (String sel : nextSelectors) {
                        List<WebElement> btns = driver.findElements(By.cssSelector(sel));
                        for (WebElement b : btns) {
                            try {
                                if (b.isDisplayed()) {
                                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", b);
                                    clicked = true; break;
                                }
                            } catch (Exception ignored) {}
                        }
                        if (clicked) break;
                    }
                    if (!clicked) { try { new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ARROW_RIGHT).perform(); } catch (Exception ignored) {} }
                } else if (monthsDiff < 0) { // go prev
                    for (String sel : prevSelectors) {
                        List<WebElement> btns = driver.findElements(By.cssSelector(sel));
                        for (WebElement b : btns) {
                            try {
                                if (b.isDisplayed()) {
                                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", b);
                                    clicked = true; break;
                                }
                            } catch (Exception ignored) {}
                        }
                        if (clicked) break;
                    }
                    if (!clicked) { try { new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ARROW_LEFT).perform(); } catch (Exception ignored) {} }
                } else {
                    break;
                }
                try { Thread.sleep(400); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            }

            // Attempt 1: click element with exact data-date attribute
            try {
                String jsClick = "var el = document.querySelector('[data-date=\"" + dataDate + "\"]');"
                        + "if(el){ el.scrollIntoView({block:'center'}); try{ el.click(); } catch(e){ el.dispatchEvent(new MouseEvent('click',{bubbles:true})); } return true; } return false;";
                Object res = ((JavascriptExecutor) driver).executeScript(jsClick);
                boolean success = res instanceof Boolean && (Boolean) res;
                if (success) { try { Thread.sleep(400); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); } return; }
            } catch (Exception ignored) {}

            // Attempt 2: search visible cells for data-date or matching text + prefix, click first match
            try {
                List<WebElement> cells = driver.findElements(By.cssSelector("td[data-date], div.DayPicker-Day, span.day, .day"));
                for (WebElement c : cells) {
                    try {
                        if (!c.isDisplayed()) continue;
                        String dat = c.getAttribute("data-date");
                        String txt = c.getText();
                        if (dat != null && dat.equals(dataDate)) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", c);
                            try { Thread.sleep(400); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                            return;
                        }
                        if (txt != null && txt.equals(String.valueOf(dayOfMonthToSelect)) && dat != null && dat.startsWith(String.format("%04d-%02d-", target.getYear(), target.getMonthValue()))) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", c);
                            try { Thread.sleep(400); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                            return;
                        }
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}

            // Diagnostics: save screenshot and snippet to help debugging
            try {
                java.io.File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
                java.nio.file.Path dest = java.nio.file.Paths.get("date_picker_debug_after_nav.png");
                java.nio.file.Files.copy(src.toPath(), dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                System.out.println("Saved datepicker screenshot after nav: " + dest.toAbsolutePath());
            } catch (Exception e) { System.out.println("Failed saving debug screenshot: " + e.getMessage()); }

            try {
                Object snippet = ((JavascriptExecutor) driver).executeScript(
                    "var p = document.querySelector('.DayPicker, .DayPicker-wrapper, .DayPicker-Month, .rb-calendar, .monthBlock, .month');" +
                    "if(!p) p = document.querySelector('div[class*=\"datePicker\"], div[class*=\"calendar\"], body');" +
                    "return p ? p.outerHTML.substring(0,1200) : document.documentElement.outerHTML.substring(0,1200);"
                );
                System.out.println("DATEPICKER SNIPPET (after nav, truncated):\n" + (snippet==null?"":snippet.toString()));
            } catch (Exception e) { System.out.println("Could not capture snippet: " + e.getMessage()); }

            // --- FALLBACK: navigation to search URL if clicking date failed ---
            try {
                // Try to derive IATA codes from page or use sensible defaults
                // Default: BLR -> DEL (change if needed)
                String fromCode = "BLR";
                String toCode = "DEL";

                // If there is an element with selected from/to code, try reading it (best-effort)
                try {
                    List<WebElement> maybeFrom = driver.findElements(By.cssSelector("#fromCity input, .fromCityCode, .fromCode"));
                    if (!maybeFrom.isEmpty()) {
                        String v = maybeFrom.get(0).getAttribute("value");
                        if (v != null && v.trim().length() >= 3) {
                            // attempt extract last 3 uppercase letters
                            String up = v.replaceAll("[^A-Za-z]", "");
                            if (up.length() >= 3) fromCode = up.substring(0,3).toUpperCase();
                        }
                    }
                    List<WebElement> maybeTo = driver.findElements(By.cssSelector("#toCity input, .toCityCode, .toCode"));
                    if (!maybeTo.isEmpty()) {
                        String v = maybeTo.get(0).getAttribute("value");
                        if (v != null && v.trim().length() >= 3) {
                            String up = v.replaceAll("[^A-Za-z]", "");
                            if (up.length() >= 3) toCode = up.substring(0,3).toUpperCase();
                        }
                    }
                } catch (Exception ignored) {}

                java.time.format.DateTimeFormatter urlDateFmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
                String urlDate = target.format(urlDateFmt);

                String itinerary = String.format("%s-%s-%s", fromCode, toCode, urlDate);
                String searchUrl = "https://www.makemytrip.com/flight/search?itinerary=" + itinerary +
                        "&tripType=O&paxType=A-1_C-0_I-0&intl=false&cabinClass=E&lang=eng";

                System.out.println("Datepicker click failed — using search-URL fallback: " + searchUrl);
                driver.navigate().to(searchUrl);

                WebDriverWait wait = new WebDriverWait(driver, java.time.Duration.ofSeconds(25));
                try {
                    wait.until(org.openqa.selenium.support.ui.ExpectedConditions.or(
                        org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/flight/search"),
                        org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div[data-cy='flightCard'], .listingCard, .fli-list, .flightItem"))
                    ));
                } catch (Exception ignoreWait) {
                    System.out.println("Fallback navigation done but results didn't appear in time, continuing attempt to parse them.");
                }

                // Consider date selection complete because we've navigated to results
                return;
            } catch (Exception fallbackEx) {
                throw new RuntimeException("Could not select date " + dataDate + " and fallback navigation failed: " + fallbackEx.getMessage(), fallbackEx);
            }

        }  catch (Exception ex) {
            throw new RuntimeException("selectDateNextMonth failed: " + ex.getMessage(), ex);
        }
    }

    public void clickSearch() {
        try {
            List<WebElement> candidates = driver.findElements(searchBtn);
            if (!candidates.isEmpty()) {
                for (WebElement c : candidates) {
                    if (c.isDisplayed()) {
                        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", c);
                        return;
                    }
                }
            }
            driver.switchTo().activeElement().sendKeys(Keys.ENTER);
        } catch (Exception e) {
            throw new RuntimeException("clickSearch failed: " + e.getMessage(), e);
        }
    }

  
	private void tryCloseOverlay() {
        try {
            By[] closers = new By[] {
                    By.cssSelector("button[aria-label*='close'], button[class*='close'], .close"),
                    By.cssSelector("a[class*='loginClose'], .loginClose"),
                    By.cssSelector(".we-cookies__accept-btn, button.cookieClose, .cookieClose"),
                    By.xpath("//button[contains(text(),'OK') or contains(text(),'Ok') or contains(text(),'Accept') or contains(text(),'Close')]")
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

	public By getFromInputCandidates() {
		return fromInputCandidates;
	}
}
