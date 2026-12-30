package com.omegaflowey.boss.registry;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.boss.BossPhaseManager;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import com.omegaflowey.boss.entity.WildFloweyEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("omegaflowey")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("spawn_wild").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition().add(ctx.getSource().getAnchor().apply(ctx.getSource()).scale(0));
                    WildFloweyEntity wf = ModEntities.WILD_FLOWEY.get().create(level);
                    if (wf != null) {
                        wf.moveTo(pos.x, pos.y, pos.z + 3, 0, 0);
                        level.addFreshEntity(wf);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("§e野生のフラウィーを召喚しました。右クリックで話しかけられます。"), true);
                    return 1;
                }))
                .then(Commands.literal("spawn_omega").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition();
                    OmegaFloweyEntity boss = ModEntities.OMEGA_FLOWEY.get().create(level);
                    if (boss != null) {
                        boss.moveTo(pos.x, pos.y + 4, pos.z + 16, 0, 0);
                        level.addFreshEntity(boss);
                        boss.beginBattleImmediately();
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("§cオメガフラウィーが降臨しました！"), true);
                    return 1;
                }))
                .then(Commands.literal("phase")
                        .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name").toLowerCase();
                            OmegaFloweyEntity boss = findNearestBoss(ctx.getSource());
                            if (boss == null) {
                                ctx.getSource().sendFailure(Component.literal("近くにオメガフラウィーがいません。"));
                                return 0;
                            }
                            if (name.equals("finale")) {
                                boss.debugForcePhase(BossPhaseManager.Stage.FINALE, 5);
                            } else if (name.equals("laser")) {
                                boss.debugForcePhase(BossPhaseManager.Stage.SAVE_OVERWRITE_LASER, 3);
                            } else {
                                try {
                                    int idx = Integer.parseInt(name) - 1;
                                    boss.debugForcePhase(BossPhaseManager.Stage.SOUL_WARNING, Math.max(0, Math.min(5, idx)));
                                } catch (NumberFormatException ex) {
                                    ctx.getSource().sendFailure(Component.literal("指定可能: 1〜6, finale, laser"));
                                    return 0;
                                }
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("§aフェーズを変更しました: " + name), true);
                            return 1;
                        })))
                .then(Commands.literal("trigger_choice").executes(ctx -> {
                    OmegaFloweyEntity boss = findNearestBoss(ctx.getSource());
                    if (boss != null) {
                        boss.debugTriggerEndingChoice();
                        ctx.getSource().sendSuccess(() -> Component.literal("§e瀕死のFIGHT/MERCYイベントを起動しました。"), true);
                        return 1;
                    }
                    ServerLevel level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition();
                    WildFloweyEntity wf = ModEntities.WILD_FLOWEY.get().create(level);
                    if (wf != null) {
                        wf.moveTo(pos.x, pos.y, pos.z + 3, 0, 0);
                        wf.setWeakenedChoiceMode(true);
                        level.addFreshEntity(wf);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("§e瀕死フラウィーを召喚しました。"), true);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    AABB box = new AABB(ctx.getSource().getPosition(), ctx.getSource().getPosition()).inflate(128);
                    int removed = 0;
                    for (Entity e : level.getEntities((Entity) null, box, ent -> ent.getType().toString().contains("omega_flowey_boss"))) {
                        e.discard();
                        removed++;
                    }
                    final int count = removed;
                    ctx.getSource().sendSuccess(() -> Component.literal("§7Omega Flowey関連エンティティを削除しました: " + count), true);
                    return 1;
                })));
    }

    private static OmegaFloweyEntity findNearestBoss(CommandSourceStack src) {
        AABB box = new AABB(src.getPosition(), src.getPosition()).inflate(128);
        List<OmegaFloweyEntity> list = src.getLevel().getEntitiesOfClass(OmegaFloweyEntity.class, box);
        return list.isEmpty() ? null : list.get(0);
    }
}
