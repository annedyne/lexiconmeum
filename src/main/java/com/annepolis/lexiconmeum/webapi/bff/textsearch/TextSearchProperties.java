package com.annepolis.lexiconmeum.webapi.bff.textsearch;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.text-search")
public class TextSearchProperties {

    private int defaultLimit = 50;
    // Caps client-requested limits; does not apply to the default.
    private int resultLimitMax = 100;


    public int getDefaultLimit() {
        return defaultLimit;
    }

    public void setDefaultLimit(int defaultLimit) {
        this.defaultLimit = defaultLimit;
    }

    public int getResultLimitMax() {
        return resultLimitMax;
    }

    public void setResultLimitMax(int resultLimitMax) {
        this.resultLimitMax = resultLimitMax;
    }
}
