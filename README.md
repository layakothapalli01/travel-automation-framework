# Travel Automation Framework (MakeMyTrip Flights)  

## Project Overview  

This is a **Selenium-based Automation Framework** built using the **Page Object Model (POM)** design pattern.  
It automates the **MakeMyTrip flight booking workflow**, identifies and prints the **cheapest and second cheapest flights**, and demonstrates handling **multiple browser tabs** — all built with **Java, TestNG, and Maven**.

---

## Features  

- ✅ Built on **Page Object Model (POM)** design  
- ✅ End-to-End (E2E) automation for flight search flow  
- ✅ Handles dynamic elements and datepickers  
- ✅ Identifies & prints **cheapest** and **second cheapest** flights  
- ✅ Automatically opens a new browser tab and navigates to **Google**  
- ✅ Uses **WebDriverManager** for driver setup 

---

## Framework Architecture  
	travel-automation-framework/
├── pom.xml
├── README.md
├── testng.xml
└── src
├── main
│ └── java
│ └── com.example
│ ├── pages
│ │ ├── BasePage.java
│ │ ├── FlightsPage.java
│ │ ├── ResultsPage.java
│ │ └── HomePage.java
│ └── utils
│ └── Config.java
└── test
└── java
└── com.example.tests
└── FlightSearchTest.java


## Project Modules  

| Module | Responsibility |
|--------|----------------|
| **BasePage** | Driver initialization, waits, screenshots, tab handling |
| **FlightsPage** | Handles search input (source, destination, date, search click) |
| **ResultsPage** | Extracts and prints cheapest flight details |
| **FlightSearchTest** | Main TestNG test case integrating all modules |
| **Config** | Configuration constants (default day, timeouts, etc.) |

=== DEBUG: START ===
Title: Flight Booking, Cheap Flights | MakeMyTrip
Current URL: https://www.makemytrip.com/flights/
=== DEBUG: END ===

Found 20 flights (first page)
Cheapest flight:
Indigo | ₹4,312 | 06:15 → 08:45
Second cheapest flight:
Air India | ₹4,399 | 07:00 → 09:25
✅ Google page opened successfully
✅ Test Completed Successfully

