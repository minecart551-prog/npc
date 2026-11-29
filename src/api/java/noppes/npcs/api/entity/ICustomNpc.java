package noppes.npcs.api.entity;

import net.minecraft.world.entity.Mob;
import noppes.npcs.api.ITimers;
import noppes.npcs.api.entity.data.INPCAdvanced;
import noppes.npcs.api.entity.data.INPCAi;
import noppes.npcs.api.entity.data.INPCDisplay;
import noppes.npcs.api.entity.data.INPCInventory;
import noppes.npcs.api.entity.data.INPCJob;
import noppes.npcs.api.entity.data.INPCRole;
import noppes.npcs.api.entity.data.INPCStats;
import noppes.npcs.api.handler.data.IDialog;
import noppes.npcs.api.handler.data.IFaction;
import noppes.npcs.api.item.IItemStack;

public interface ICustomNpc<T extends Mob> extends IMob<T> {
	
	public INPCDisplay getDisplay();

	public INPCInventory getInventory();

	public INPCStats getStats();

	public INPCAi getAi();

	public INPCAdvanced getAdvanced();
	
	public IFaction getFaction();

	public void setFaction(int id);

	public INPCRole getRole();
	
	public INPCJob getJob();
	
	public ITimers getTimers();

	public int getHomeX();

	public int getHomeY();

	public int getHomeZ();
	
	/**
	 * @return Incase the npc is a Follower or Companion it will return the one who its following. Also works for scene followers
	 */
	public IEntityLiving getOwner();

	public void setHome(int x, int y, int z);

	/**
	 * Basically completely resets the npc. This will also call the Init script
	 */
	public void reset();

	public void say(String message);

	public void sayTo(IPlayer player, String message);

	/**
	 * @param item The item you want to shoot
	 * @param accuracy Accuracy of the shot (1-100)
	 */
	public IProjectile shootItem(IEntityLiving target, IItemStack item, int accuracy);

	/**
	 * @param item The item you want to shoot
	 * @param accuracy Accuracy of the shot (1-100)
	 * @return 
	 */
	public IProjectile shootItem(double x, double y, double z, IItemStack item, int accuracy);

	/**
	 * If the player can't carry the item it will fall on the ground. (unless the player is in creative)
	 */
	public void giveItem(IPlayer player, IItemStack item);

	/**
	 * @param slot (0-11)
	 */
	public void setDialog(int slot, IDialog dialog);
	
	/**
	 * @param slot (0-11)
	 */
	public IDialog getDialog(int slot);
	
	/**
	 * Force update client. Normally it updates client once every 10 ticks
	 */
	public void updateClient();

	/**
	 * On servers the enable-command-block option in the server.properties needs to be set to true <br>
	 * Use /gamerule commandBlockOutput false/true to turn off/on command block feedback <br>
	 * Setting NpcUseOpCommands to true in the CustomNPCs.cfg should allow the npc to run op commands, be warned this could be a major security risk, use at own risk <br>
	 * For permission plugins the commands are run under uuid:c9c843f8-4cb1-4c82-aa61-e264291b7bd6 and name:[customnpcs]
	 * @param command The command to be executed
	 * @return Returns the commands output
	 */
	public String executeCommand(String command);

	/**
	 * Fires trigger event for npc scripts
	 * @param id, Id for the event
	 * @param arguments, arguments you can give with it
	 */
	public void trigger(int id, Object... arguments);

	/**
	 * Whether this NPC may be auto-picked-up / ride ImmersiveAircraft vehicles.
	 * @return true by default
	 */
	public boolean canRideVehicles();

	/**
	 * Set whether this NPC may ride ImmersiveAircraft vehicles.
	 */
	public void setCanRideVehicles(boolean bo);

	/**
	 * Enable/disable real TACZ gears: when true and a TACZ gun is held in the
	 * mainhand, the NPC fires it like a player (damage, rate, durability, ammo
	 * from the NPC inventory) and its armor takes damage like a player's.
	 */
	public void useRealGears(boolean bo);

	/**
	 * @return whether real TACZ gears mode is enabled
	 */
	public boolean isUsingRealGears();
	/**
	 * Adds another script file to this NPC's scripts. The file must be a
	 * registered script (from the scripts folder, e.g. "traders/new/gunshop.js").
	 * It is attached to the currently running script container (or the first
	 * container if called outside of a script event) and re-evaluated on the
	 * next script event.
	 * @param scriptName The name of the script file to add
	 * @return true if the script was found and added (or already present)
	 */
	public boolean addScript(String scriptName);

	/**
	 * Adds another registered script file to a specific script container (tab)
	 * of this NPC, by index (0-based). If {@code containerIndex} equals the
	 * current number of containers a new (empty) container is created first.
	 * @return true if the script was found and added (or already present)
	 */
	public boolean addScript(int containerIndex, String scriptName);

	/**
	 * Creates a new (empty) script container (tab) on this NPC.
	 * @return the index of the new container, or -1 on failure
	 */
	public int addScriptContainer();

	/**
	 * @return the number of script containers (tabs) on this NPC
	 */
	public int getScriptCount();

	/**
	 * @return The names of all currently registered script files (from the
	 *         scripts folder), usable with addScript().
	 */
	public String[] getAvailableScripts();
	
}
