package noppes.npcs.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import noppes.npcs.EventHooks;
import noppes.npcs.api.NpcAPI;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.api.IPos;
import noppes.npcs.api.IWorld;

/**
 * /commandcontrol — player command that opens the faction squad-control GUI.
 *
 * It does not open a GUI itself: it fires a standard script trigger event
 * into the global ForgeScript (raidcore.js), whose trigger() handler builds
 * and shows the custom GUI for the calling player. The GUI's button events
 * route back to the same script container (CustomGuiWrapper captures
 * ScriptContainer.Current at creation time), so all commander GUI logic
 * lives in one server-side script.
 */
public class CmdCommandControl {

	/** Trigger id passed to scripts for /commandcontrol. */
	public static final int TRIGGER_ID = 777001;

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("commandcontrol")
				.executes(context -> {
					CommandSourceStack source = context.getSource();
					Entity entity = source.getEntity();
					if (!(entity instanceof ServerPlayer)) {
						source.sendFailure(net.minecraft.network.chat.Component.literal("Players only"));
						return 0;
					}
					if (noppes.npcs.controllers.ScriptController.Instance == null
							|| !noppes.npcs.controllers.ScriptController.Instance.forgeScripts.isEnabled()) {
						source.sendFailure(net.minecraft.network.chat.Component.literal(
								"The command control script (raidcore) is not enabled"));
						return 0;
					}
					ServerPlayer player = (ServerPlayer) entity;

					IWorld iworld = NpcAPI.Instance().getIWorld((net.minecraft.server.level.ServerLevel) player.level());
					IEntity ientity = NpcAPI.Instance().getIEntity(player);
					IPos ipos = NpcAPI.Instance().getIPos(player.getX(), player.getY(), player.getZ());
					EventHooks.onScriptTriggerEvent(TRIGGER_ID, iworld, ipos, ientity,
							new Object[]{ player.getName().getString() });
					return 1;
				}));
	}
}
