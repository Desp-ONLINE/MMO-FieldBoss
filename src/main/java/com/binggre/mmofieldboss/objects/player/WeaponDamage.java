package com.binggre.mmofieldboss.objects.player;

import lombok.Getter;

@Getter
public class WeaponDamage {

    private final String name;
    private double totalDamage;
    private int hits;
    private double maxHit;

    public WeaponDamage(String name) {
        this.name = name;
    }

    public void add(double damage) {
        totalDamage += damage;
        hits++;
        maxHit = Math.max(maxHit, damage);
    }
}
