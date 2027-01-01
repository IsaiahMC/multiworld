package me.isaiah.multiworld.command;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

import me.isaiah.multiworld.I18n;
import me.isaiah.multiworld.MultiworldMod;
import me.isaiah.multiworld.Utils;
import me.isaiah.multiworld.config.*;

public class TpCommand implements Command {

    public static int run(MinecraftServer mc, ServerPlayer plr, String[] args) {
        HashMap<String,ServerLevel> worlds = new HashMap<>();
        mc.levelKeys().forEach(r -> {
            ServerLevel world = mc.getLevel(r);
            worlds.put(r.identifier().toString(), world);
        });
        
        String arg1 = args[1];
        if (arg1.indexOf(':') == -1) arg1 = "multiworld:" + arg1;
        
        if (null == plr) {
        	// Console
        	if (args.length <= 2) {
        		return 0;
        	}

        	String target = args[2];
        	plr = mc.getPlayerList().getPlayerByName(target);
        	if (null == plr) {
        		return 0;
        	}
        }

        if (worlds.containsKey(arg1)) {
            ServerLevel w = worlds.get(arg1);
            BlockPos sp = SpawnCommand.resolveSpawnForTeleport(w, plr);

            // Send Teleporting Message
            if (null != I18n.TELEPORTING) {
                I18n.message(plr, I18n.TELEPORTING);
            }

            plr.stopRiding();
            plr.resetFallDistance();
            MultiworldMod.get_world_creator().teleleport(plr, w, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);

            return 1;
        }
        return 1;
    }
    
    /**
     * net.minecraft.class_3218.method_29200
     * 
     * TODO: check why method_29200 removed in 1.20.1
     */
    public static void method_29200_createEndSpawnPlatform(ServerLevel world) {
        BlockPos lv = ServerLevel.END_SPAWN_POINT;
        int i = lv.getX();
        int j = lv.getY() - 2;
        int k = lv.getZ();
        BlockPos.betweenClosed(i - 2, j + 1, k - 2, i + 2, j + 3, k + 2).forEach(pos -> world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        BlockPos.betweenClosed(i - 2, j, k - 2, i + 2, j, k + 2).forEach(pos -> world.setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState()));
    }

    public static BlockPos findSafePos(ServerLevel w, BlockPos sp) {
        // Ensure destination chunk is loaded before inspecting blocks
        w.getChunkAt(sp);

        int minY = getMinY(w);
        int maxY = minY + w.getHeight();

        int startY = Math.max(minY + 1, Math.min(sp.getY(), maxY - 2));
        BlockPos pos = new BlockPos(sp.getX(), startY, sp.getZ());

        // Move upward if feet or head block is obstructed
        while (pos.getY() < maxY - 1 && (isObstructed(w, pos) || isObstructed(w, pos.above()))) {
            pos = pos.above();
        }

        if (isObstructed(w, pos) || isObstructed(w, pos.above())) {
            return sp;
        }

        // Already standing directly on a solid floor (supports 1-block-thick floors/bridges)
        if (isSolidFloor(w, pos.below())) {
            return pos;
        }

        // Scan downward for a solid dry floor, stopping before fluids or build minimum
        BlockPos candidate = pos;
        while (candidate.getY() > minY + 1 && !isSolidFloor(w, candidate.below())) {
            BlockPos next = candidate.below();
            if (isObstructed(w, next) || !w.getBlockState(next).getFluidState().isEmpty()) {
                break;
            }
            candidate = next;
        }

        // Only move downward if a solid floor was found (avoids dropping into void/fluid)
        if (isSolidFloor(w, candidate.below())) {
            return candidate;
        }

        return pos;
    }

    private static boolean isObstructed(ServerLevel w, BlockPos pos) {
        return !w.getBlockState(pos).getCollisionShape(w, pos).isEmpty();
    }

    private static boolean isSolidFloor(ServerLevel w, BlockPos pos) {
        return !w.getBlockState(pos).getCollisionShape(w, pos).isEmpty();
    }

    private static int getMinY(ServerLevel w) {
        // #if mc2111 mc261 mc262 mc263
        // return w.getMinY();
        // #else
        return w.getMinBuildHeight();
        // #endif
    }
	
	// getSpawnPos
	public static BlockPos multiworld_method_43126(ServerLevel world) {
        return SpawnCommand.multiworld_method_43126(world);
    }
	
	public static String read_env_from_config(String idStr, Identifier id) {
        /*
		File config_dir = new File("config");
        config_dir.mkdirs();
		
		String[] spl = id.split(":");
        
        File cf = new File(config_dir, "multiworld"); 
        cf.mkdirs();

        File worlds = new File(cf, "worlds");
        worlds.mkdirs();

        File namespace = new File(worlds, spl[0]);
        namespace.mkdirs();

        File wc = new File(namespace, spl[1] + ".yml");
        */
        FileConfiguration config;
        try {
			config = Utils.getConfigOrNull(id);
			if (null == config || !config.is_set("environment")) {
				return "NORMAL";
			}
			String env = config.getString("environment");
			return env;
        } catch (Exception e) {
            e.printStackTrace();
        }
		return "NORMAL";
    }

}
