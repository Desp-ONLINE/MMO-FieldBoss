package com.binggre.mmofieldboss.objects.player;

import com.binggre.mmofieldboss.MMOFieldBoss;
import com.binggre.mmofieldboss.config.FieldBossConfig;
import com.binggre.mmofieldboss.objects.FieldBoss;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public class PlayerJoinBoss {

    private double damage = 0;
    @Setter
    private Integer nowJoinedId;

    private LocalDateTime lastHitTime = LocalDateTime.of(2000, 1, 1, 1, 1, 1);
    private String killCountDate;
    private int todayKillCount;
    // 처치 카운트를 귀속시킬 날짜(입장 가능 시점 기준). 자정 직전 입장 → 자정 이후 처치 시 다음 날 카운트를 소모하지 않도록 한다.
    private String enterDate;
    // 무기별 데미지 (처치 시 전투 분석 표시용). 진행 중인 토벌에서만 의미 있으므로 저장하지 않는다.
    private transient Map<String, WeaponDamage> weaponDamages;

    public boolean isAFK() {
        FieldBossConfig config = MMOFieldBoss.getPlugin().getFieldBossConfig();
        int afkSeconds = config.getAfkSeconds();

        long secondsDifference = Duration.between(this.lastHitTime, LocalDateTime.now()).getSeconds();
        return secondsDifference > afkSeconds;
    }

    public void addDamage(double damage, String weaponKey, String weaponName) {
        this.damage += damage;
        lastHitTime = LocalDateTime.now();

        if (weaponDamages == null) {
            weaponDamages = new LinkedHashMap<>();
        }
        weaponDamages.computeIfAbsent(weaponKey, key -> new WeaponDamage(weaponName)).add(damage);
    }

    public List<WeaponDamage> getWeaponDamagesSorted() {
        if (weaponDamages == null) {
            return List.of();
        }
        List<WeaponDamage> sorted = new ArrayList<>(weaponDamages.values());
        sorted.sort(Comparator.comparingDouble(WeaponDamage::getTotalDamage).reversed());
        return sorted;
    }

    public int getTodayKillCount() {
        return getKillCount(LocalDate.now());
    }

    public int getKillCount(LocalDate date) {
        LocalDate stored = parseKillCountDate();
        if (stored == null || !stored.equals(date)) {
            return 0;
        }
        return todayKillCount;
    }

    private LocalDate parseKillCountDate() {
        if (killCountDate == null || killCountDate.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(killCountDate);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public boolean isDailyLimitReached(FieldBoss fieldBoss) {
        return isDailyLimitReached(fieldBoss, LocalDate.now());
    }

    // 입장 가능 시점 날짜 기준으로 제한을 체크한다. (자정을 걸친 세션은 열린 날짜의 카운트를 사용)
    public boolean isDailyLimitReached(FieldBoss fieldBoss, LocalDate date) {
        int limit = fieldBoss.getDailyLimit();
        if (limit <= 0) {
            return false;
        }
        return getKillCount(date) >= limit;
    }

    public int getRemainingDaily(FieldBoss fieldBoss) {
        int limit = fieldBoss.getDailyLimit();
        if (limit <= 0) {
            return -1;
        }
        return Math.max(0, limit - getTodayKillCount());
    }

    public void markEnter(LocalDate date) {
        this.enterDate = (date != null ? date : LocalDate.now()).toString();
    }

    private LocalDate parseEnterDate() {
        if (enterDate == null || enterDate.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(enterDate);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public void completeJoin() {
        LocalDate countDate = parseEnterDate();
        if (countDate == null) {
            countDate = LocalDate.now();
        }
        reset();

        LocalDate stored = parseKillCountDate();
        if (stored == null || !stored.equals(countDate)) {
            killCountDate = countDate.toString();
            todayKillCount = 1;
        } else {
            todayKillCount++;
        }
    }

    public void resetDailyCount() {
        killCountDate = null;
        todayKillCount = 0;
    }

    public void reset() {
        damage = 0;
        nowJoinedId = null;
        enterDate = null;
        weaponDamages = null;
    }
}
