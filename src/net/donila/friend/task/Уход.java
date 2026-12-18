/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public final class Уход
extends PersistentState {
    public static final boolean ВКЛЮЧЁН = true;
    static final int ЧАСТИЦ = 320;
    private static final String ИМЯ = "mcfriend_borya_left";
    private static final PersistentState.Type<Уход> FACTORY = new PersistentState.Type<>(Уход::new, Уход::load, null);
    private boolean ушёл;

    private Уход() {
    }

    private static Уход load(NbtCompound тег, RegistryWrapper.WrapperLookup реестры) {
        Уход у = new Уход();
        у.ушёл = тег.getBoolean("ушёл");
        return у;
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("ушёл", this.ушёл);
        return nbt;
    }

    private static Уход of(MinecraftServer сервер) {
        return (Уход)сервер.getOverworld().getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean ушёл(World мир) {
        if (!(мир instanceof ServerWorld)) return false;
        ServerWorld с = (ServerWorld)мир;
        if (!Уход.of((MinecraftServer)с.getServer()).ушёл) return false;
        return true;
    }

    public static void забытьДляПроверки(ServerWorld мир) {
        Уход у = Уход.of(мир.getServer());
        у.ушёл = false;
        у.markDirty();
    }

    /**
     * Снять «ушёл навсегда». Нужно для честной ошибки: игрок может заложить
     * проход, не желая обидеть Борю (issue #14), а флаг переживает перезапуск
     * и весь мир остаётся без Бори. Команда {@code /боря верни} зовёт его
     * обратно.
     */
    public static boolean вернуть(ServerWorld мир) {
        Уход у = Уход.of(мир.getServer());
        if (!у.ушёл) {
            return false;
        }
        у.ушёл = false;
        у.markDirty();
        McFriend.LOGGER.info("Боря: «ушёл навсегда» снято — возвращаю");
        return true;
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((сущность, мир) -> {
            if (сущность instanceof BoryaEntity && Уход.ушёл((World)мир)) {
                McFriend.LOGGER.info("Боря: он ушёл из этого мира навсегда — не появляется");
                net.donila.friend.entity.Появление.забыть((BoryaEntity)сущность);
                сущность.discard();
            }
        });
    }

    static void предупредить(BoryaEntity who, PlayerEntity ты) {
        McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ, Set.of(), ты);
            ты.sendMessage((Text)Text.translatable((String)"mcfriend.walled.warn").formatted(Formatting.RED));
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ);
        }
    }

    static void сказатьПрощай(BoryaEntity who, PlayerEntity ты) {
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_УХОЖУ, Set.of(), ты);
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_УХОЖУ);
        }
    }

    static void уйти(BoryaEntity who, ServerWorld мир) {
        if (who.isRemoved()) {
            return;
        }
        Vec3d где = who.getPos();
        мир.spawnParticles((ParticleEffect)ParticleTypes.PORTAL, где.x, где.y + (double)who.getHeight() * 0.5, где.z, 320, 0.6, (double)who.getHeight() * 0.5, 0.6, 0.8);
        мир.playSound(null, где.x, где.y, где.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 1.0f, 1.0f);
        LightningEntity молния = (LightningEntity)EntityType.LIGHTNING_BOLT.create((World)мир);
        if (молния != null) {
            // Молния ухода — только картинка: настоящая поджигала бы и била блоки.
            молния.setCosmetic(true);
            молния.refreshPositionAfterTeleport(где.x, где.y, где.z);
            мир.spawnEntity((Entity)молния);
        }
        for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
            игрок.sendMessage((Text)Text.translatable((String)"mcfriend.walled.left").formatted(Formatting.RED));
        }
        Уход у = Уход.of(мир.getServer());
        у.ушёл = true;
        у.markDirty();
        McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда, у {} {} {}", new Object[]{Math.round(где.x), Math.round(где.y), Math.round(где.z)});
        // Без этого в сохранении оставалась запись «у игрока есть Боря»:
        // яйцо отвечало «Боря уже с тобой», хотя сущности в мире нет, и
        // вернуть его было нечем (issue #14).
        net.donila.friend.entity.Появление.забыть(who);
        who.discard();
    }
}

