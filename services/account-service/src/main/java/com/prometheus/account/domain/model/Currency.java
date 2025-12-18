package com.prometheus.account.domain.model;

/**
 * Currency Enum - Supported currencies in the banking platform.
 * 
 * Each currency specifies its decimal places for proper Money handling.
 */
public enum Currency {
    USD("US Dollar", "$", 2),
    EUR("Euro", "€", 2),
    GBP("British Pound", "£", 2),
    EGP("Egyptian Pound", "E£", 2),
    SAR("Saudi Riyal", "﷼", 2),
    AED("UAE Dirham", "د.إ", 2),
    BTC("Bitcoin", "₿", 8);
    
    private final String displayName;
    private final String symbol;
    private final int decimalPlaces;
    
    Currency(String displayName, String symbol, int decimalPlaces) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.decimalPlaces = decimalPlaces;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getSymbol() {
        return symbol;
    }
    
    public int getDecimalPlaces() {
        return decimalPlaces;
    }
}
