package com.binggre.mmofieldboss.listener;

import com.binggre.mmofieldboss.MMOFieldBoss;
import com.binggre.mmofieldboss.objects.BossSession;
import com.binggre.mmofieldboss.objects.FieldBoss;
import com.binggre.mmofieldboss.objects.FieldBossData;
import com.binggre.mmofieldboss.objects.player.PlayerFieldBoss;
import com.binggre.mmofieldboss.objects.player.PlayerJoinBoss;
import com.binggre.mmofieldboss.repository.FieldBossRepository;
import com.binggre.mmofieldboss.repository.PlayerRepository;
import io.lumine.mythic.bukkit.BukkitAPIHelper;
import io.lumine.mythic.core.mobs.ActiveMob;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.swlab.idedamagesystem.api.IDEDamageEvent;
import org.swlab.idedamagesystem.api.IDEDamageWeapon;

public class EntityListener implements Listener {

    private final PlayerRepository playerRepository = MMOFieldBoss.getPlugin().getPlayerRepository();
    private final FieldBossRepository fieldBossRepository = MMOFieldBoss.getPlugin().getFieldBossRepository();
    private final BukkitAPIHelper mythicMobAPI = new BukkitAPIHelper();

    // idedamage 공격이 실제로 들어갔을 때만 호출됨 (최종 데미지, 방어력 적용 전)
    @EventHandler
    public void onDamage(IDEDamageEvent event) {
        Player player = event.getAttacker();
        if (player == null) {
            return;
        }

        FieldBoss fieldBoss = resolveFieldBoss(event.getVictim());
        if (fieldBoss == null) {
            return;
        }

        FieldBossData data = fieldBoss.getDataThisServer();
        BossSession session = data != null ? data.getSession() : null;
        if (session != null && !session.isParticipant(player.getUniqueId())) {
            session.getParticipants().add(player.getUniqueId());
        }

        PlayerFieldBoss playerFieldBoss = playerRepository.getOrCreate(player);
        PlayerJoinBoss playerJoinBoss = playerFieldBoss.getJoin(fieldBoss.getId());
        playerJoinBoss.setNowJoinedId(fieldBoss.getId());
        IDEDamageWeapon weapon = event.getWeapon();
        playerJoinBoss.addDamage(event.getDamage(), weapon.key(), weapon.name());
    }

    @EventHandler
    public void onDeath(MythicMobDeathEvent event) {
        // 막타가 도트/스킬/소환수 데미지면 getKiller()가 null/비플레이어가 될 수 있음.
        // 이 경우에도 처치는 처리되어야 하므로 player == null 로 onKill 진입 (막타는 최근 타격자로 대체).
        LivingEntity killer = event.getKiller();
        Player player = (killer instanceof Player p) ? p : null;

        // 보스 식별은 소환된 MythicMobs 의 내부 이름으로만 판단한다.
        // (휘발성 메타데이터에 의존하면 청크 리로드/페이즈 전환 시 처치가 누락됨)
        String mythicName = event.getMobType() != null ? event.getMobType().getInternalName() : null;
        FieldBoss fieldBoss = findByMythicName(mythicName);
        if (fieldBoss == null) {
            return;
        }
        FieldBossData data = fieldBoss.getDataThisServer();
        if (data == null) {
            return;
        }
        data.onKill(player);
    }

    // 피격 엔티티 → 미틱 내부 이름 → 등록된 필드보스
    private FieldBoss resolveFieldBoss(Entity entity) {
        if (entity == null || !mythicMobAPI.isMythicMob(entity)) {
            return null;
        }
        ActiveMob activeMob = mythicMobAPI.getMythicMobInstance(entity);
        if (activeMob == null || activeMob.getType() == null) {
            return null;
        }
        return findByMythicName(activeMob.getType().getInternalName());
    }

    private FieldBoss findByMythicName(String mythicName) {
        if (mythicName == null) {
            return null;
        }
        for (FieldBoss fieldBoss : fieldBossRepository.values()) {
            if (mythicName.equals(fieldBoss.getMythicMob())) {
                return fieldBoss;
            }
        }
        return null;
    }
}
