package com.clashgenius.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class CardCatalog {

    public static List<Card> load(Context context) throws Exception {
        List<Card> cards = new ArrayList<>();

        StringBuilder json = new StringBuilder();

        try (InputStream input =
                     context.getAssets().open("cards_catalog.json");
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(input, StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
        }

        JSONObject root = new JSONObject(json.toString());
        JSONArray array = root.getJSONArray("cards");

        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);

            Integer elixirCost = item.isNull("elixir_cost")
                    ? null : item.getInt("elixir_cost");

            Card card = new Card(
                    item.getInt("id"),
                    item.getString("name"),
                    item.getString("name_en"),
                    elixirCost,
                    item.optBoolean("elixir_variable", false),
                    item.optInt("ability_cost", 0),
                    item.optString("image", ""),
                    item.optBoolean("evolution_available", false)
            );

            cards.add(card);
        }

        return cards;
    }
}
