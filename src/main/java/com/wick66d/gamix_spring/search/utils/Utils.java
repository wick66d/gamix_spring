package com.wick66d.gamix_spring.search.utils;

public class Utils {
    public static String sanitizeSearch(String term) {
        if(term == null || term.length() < 3 || term.isBlank()){
            return "";
        }

        String sanitizedSearch = term.replaceAll("[^\\w\\s]", " ").trim();

        if(sanitizedSearch.length() < 3 || sanitizedSearch.isBlank()){
            return "";
        }

        return sanitizedSearch;
    }
}
