package me.isaiah.multiworld.command;

import java.io.IOException;

import me.isaiah.multiworld.I18n;
import me.isaiah.multiworld.MultiworldMod;
import me.isaiah.multiworld.Utils;
import me.isaiah.multiworld.config.FileConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public class SpawnCommand implements Command {

    public static int run(MinecraftServer mc, ServerPlayer plr, String[] args) {
        ServerLevel w = Command.getWorldFor(plr);
        BlockPos sp = resolveSpawnForTeleport(w, plr);

        // Don't use LivingEntity.randomTeleport here: it silently returns false
        // when the destination chunk is unloaded or obstructed.
        plr.stopRiding();
        plr.resetFallDistance();
        MultiworldMod.get_world_creator().teleleport(plr, w, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);
        return 1;
    }

    /**
     * Returns the custom spawn configured via {@code /mw setspawn}, or {@code null}
     * if no custom spawn has been saved for this world.
     */
    public static BlockPos getCustomSpawn(ServerLevel w) {
        Utils.getConfigDir();

        Identifier id = w.dimension().identifier();
        try {
            FileConfiguration config = Utils.getConfigOrNull(id);
            if (null != config && config.is_set("spawnpos")) {
                return BlockPos.of(config.getLong("spawnpos"));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Returns {@code true} if {@code w} is the vanilla End or a custom End-type world.
     */
    public static boolean isEndWorld(ServerLevel w) {
        if (w.dimension() == Level.END) {
            return true;
        }
        try {
            if (null != MultiworldMod.get_world_creator() && MultiworldMod.get_world_creator().is_the_end(w)) {
                return true;
            }
        } catch (NoSuchMethodError | Exception e) {
        }
        Identifier id = w.dimension().identifier();
        String env = TpCommand.read_env_from_config(id.toString(), id);
        return null != env && env.equalsIgnoreCase("END");
    }

    public static BlockPos getSpawn(ServerLevel w) {
        BlockPos custom = getCustomSpawn(w);
        if (null != custom) {
            return custom;
        }
        if (isEndWorld(w)) {
            return ServerLevel.END_SPAWN_POINT;
        }
        return multiworld_method_43126(w);
    }

    /**
     * Resolves a safe teleport destination for {@code w}'s spawn, creating the default
     * End obsidian platform only when teleporting to an End world with no custom spawn.
     */
    public static BlockPos resolveSpawnForTeleport(ServerLevel w, ServerPlayer plr) {
        BlockPos custom = getCustomSpawn(w);
        BlockPos sp;
        if (null != custom) {
            sp = custom;
        } else if (isEndWorld(w)) {
            TpCommand.method_29200_createEndSpawnPlatform(w);
            sp = ServerLevel.END_SPAWN_POINT;
        } else {
            sp = multiworld_method_43126(w);
        }

        if (null == sp) {
            if (null != plr && null != I18n.NULL_SPAWN) {
                I18n.message(plr, I18n.NULL_SPAWN);
            }
            sp = new BlockPos(1, 40, 1);
        }

        return TpCommand.findSafePos(w, sp);
    }
	
	// getSpawnPos
	public static BlockPos multiworld_method_43126(ServerLevel world) {
		BlockPos pos = MultiworldMod.get_world_creator().get_spawn(world);
		
        if (!world.getWorldBorder().isWithinBounds(pos)) {
        	BlockPos pp = MultiworldMod.get_world_creator().get_pos(world.getWorldBorder().getCenterX(), 0.0, world.getWorldBorder().getCenterZ());
        	pos = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pp);
        }
        return pos;
    }

}
