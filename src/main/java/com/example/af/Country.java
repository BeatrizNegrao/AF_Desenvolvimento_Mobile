package com.example.af;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

public class Country {
    @SerializedName("name")
    private Map<String, String> name;
    private List<String> capital;

    public Country() {
    }

    public String getCommonName() {
        if (name != null && name.containsKey("common")) {
            return name.get("common");
        }
        return "Nome Indisponível";
    }

    public String getCapitalString() {
        if (capital != null && !capital.isEmpty()) {
            return capital.get(0);
        }
        return "Capital Indisponível";
    }
}