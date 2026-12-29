package sp;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public class SpCheats implements ModInitializer {
    public static volatile float hitbox = 0.0f;
    public static volatile boolean spam;
    public static volatile boolean stunSlam;
    public static volatile boolean totem;
    public static volatile int box = 0;
    private static LivingEntity target;

    private static boolean allowed(MinecraftServer s) {
        return s != null && !s.isDedicated() && !s.isRemote();
    }

    // passt, egal ob ein Sound direkt oder als Registry-Eintrag vorliegt
    private static SoundEvent sound(SoundEvent s) { return s; }
    private static SoundEvent sound(RegistryEntry<SoundEvent> s) { return s.value(); }

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("sp")
            .then(CommandManager.literal("hitbox").then(CommandManager.argument("extra", FloatArgumentType.floatArg(0.0f, 1.0f)).executes(c -> {
                float v = FloatArgumentType.getFloat(c, "extra");
                if (allowed(c.getSource().getServer())) hitbox = v;
                return say(c, "Hitbox +" + v);
            })))
            .then(CommandManager.literal("spam").executes(c -> { spam = !spam; target = null; return say(c, "Mace-Spam: " + spam); }))
            .then(CommandManager.literal("stunslam").executes(c -> { stunSlam = !stunSlam; return say(c, "Stun-Slam: " + stunSlam); }))
            .then(CommandManager.literal("totem").executes(c -> { totem = !totem; return say(c, "Totem-Dummy: " + totem); }))
            .then(CommandManager.literal("box").then(CommandManager.argument("size", IntegerArgumentType.integer(0, 2)).executes(c -> {
                box = IntegerArgumentType.getInteger(c, "size");
                return say(c, "Obsidian-Box: " + box);
            })))));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayerEntity p) || !(world instanceof ServerWorld level)
                    || !allowed(level.getServer()) || !(entity instanceof LivingEntity t)
                    || !p.getMainHandStack().isOf(Items.MACE)) {
                return ActionResult.PASS;
            }
            if (stunSlam && t.isBlocking()) {
                if (t instanceof PlayerEntity other) {
                    other.getItemCooldownManager().set(new ItemStack(Items.SHIELD), 100);
                }
                t.clearActiveItem();
                level.playSound(null, t.getBlockPos(), sound(SoundEvents.ITEM_SHIELD_BREAK), SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            if (box > 0) trap(level, p, t, box);
            if (spam && p.isOnGround()) {
                target = t;
                popHit(level, p, t);
            }
            return ActionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!allowed(server)) {
                hitbox = 0.0f;
                target = null;
                return;
            }
            if (target == null || server.getTicks() % 4 != 0) return;
            var players = server.getPlayerManager().getPlayerList();
            if (players.isEmpty()) return;
            ServerPlayerEntity p = players.get(0);
            if (spam && target.isAlive() && target.getEntityWorld() == p.getEntityWorld() && p.isOnGround()
                    && p.getMainHandStack().isOf(Items.MACE) && p.distanceTo(target) < 4.0f
                    && p.getEntityWorld() instanceof ServerWorld level) {
                popHit(level, p, target);
            } else {
                target = null;
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            hitbox = 0.0f;
            box = 0;
            totem = false;
            stunSlam = false;
            spam = false;
            target = null;
        });
    }

    private static void popHit(ServerWorld level, ServerPlayerEntity p, LivingEntity t) {
        if (totem && t.getOffHandStack().isEmpty()) {
            t.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
        t.timeUntilRegen = 0;
        p.swingHand(Hand.MAIN_HAND, true);
        t.damage(level, p.getDamageSources().playerAttack(p), 100.0f);
    }

    private static void trap(ServerWorld level, ServerPlayerEntity p, LivingEntity t, int size) {
        BlockPos base = size == 1 ? t.getBlockPos() : BlockPos.ofFloored(t.getX() - 0.5, t.getY(), t.getZ() - 0.5);
        t.requestTeleport(base.getX() + size / 2.0, base.getY(), base.getZ() + size / 2.0);
        for (int x = -1; x <= size; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -1; z <= size; z++) {
                    boolean inside = x >= 0 && x < size && z >= 0 && z < size && y >= 0 && y < 2;
                    BlockPos pos = base.add(x, y, z);
                    if (!level.getBlockState(pos).isReplaceable() || p.getBoundingBox().intersects(new Box(pos))) continue;
                    level.setBlockState(pos, (inside ? Blocks.COBWEB : Blocks.OBSIDIAN).getDefaultState());
                }
            }
        }
    }

    private static int say(CommandContext<ServerCommandSource> c, String msg) {
        String text = allowed(c.getSource().getServer()) ? msg : "Nur im Singleplayer (ohne LAN) verf\u00fcgbar.";
        c.getSource().sendFeedback(() -> Text.literal(text), false);
        return 1;
    }
}
