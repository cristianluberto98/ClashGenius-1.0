package com.clashgenius.app;

public class Card {
    private final int id;
    private final String name;
    private final String nameEn;
    private final Integer elixirCost;
    private final boolean elixirVariable;
    private final int abilityCost;
    private final String image;
    private final boolean evolutionAvailable;

    public Card(int id, String name, String nameEn,
                Integer elixirCost, boolean elixirVariable,
                int abilityCost, String image,
                boolean evolutionAvailable) {
        this.id = id;
        this.name = name;
        this.nameEn = nameEn;
        this.elixirCost = elixirCost;
        this.elixirVariable = elixirVariable;
        this.abilityCost = abilityCost;
        this.image = image;
        this.evolutionAvailable = evolutionAvailable;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getNameEn() { return nameEn; }
    public Integer getElixirCost() { return elixirCost; }
    public boolean isElixirVariable() { return elixirVariable; }
    public int getAbilityCost() { return abilityCost; }
    public String getImage() { return image; }
    public boolean hasEvolution() { return evolutionAvailable; }
}
