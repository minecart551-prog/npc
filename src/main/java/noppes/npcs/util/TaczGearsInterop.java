package noppes.npcs.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * Reflection bridge to TACZ (tacz guns). CustomNPCs must load without TACZ,
 * so everything is resolved lazily by name and only JDK/Minecraft types are
 * used in reflected signatures.
 */
public class TaczGearsInterop {
	private static final Logger logger = LoggerFactory.getLogger("customnpcs");

	private static final String IGUN = "com.tacz.guns.api.item.IGun";
	private static final String IAMMO = "com.tacz.guns.api.item.IAmmo";
	private static final String OPERATOR = "com.tacz.guns.api.entity.IGunOperator";

	private static volatile boolean probed = false;
	private static volatile boolean available = false;
	private static Throwable probeFailure;

	private static Method getIGunOrNull;
	private static Method getIAmmoOrNull;
	private static Method isAmmoOfGun;
	private static Method fromLivingEntity;
	private static Method initialData;
	private static Method draw;
	private static Method shoot;
	private static Method bolt;
	private static Method reload;
	private static Method getCurrentAmmoCount;
	private static Method setCurrentAmmoCount;
	private static Method hasBulletInBarrel;
	private static Method setBulletInBarrel;

	public static boolean isAvailable() {
		if (!probed)
			probe();
		return available;
	}

	private static synchronized void probe() {
		if (probed)
			return;
		probed = true;
		try {
			ClassLoader loader = TaczGearsInterop.class.getClassLoader();
			Class<?> iGun = Class.forName(IGUN, false, loader);
			Class<?> iAmmo = Class.forName(IAMMO, false, loader);
			Class<?> op = Class.forName(OPERATOR, false, loader);

			getIGunOrNull = iGun.getMethod("getIGunOrNull", ItemStack.class);
			getIAmmoOrNull = iAmmo.getMethod("getIAmmoOrNull", ItemStack.class);
			isAmmoOfGun = iAmmo.getMethod("isAmmoOfGun", ItemStack.class, ItemStack.class);
			getCurrentAmmoCount = iGun.getMethod("getCurrentAmmoCount", ItemStack.class);
			setCurrentAmmoCount = iGun.getMethod("setCurrentAmmoCount", ItemStack.class, int.class);
			hasBulletInBarrel = iGun.getMethod("hasBulletInBarrel", ItemStack.class);
			setBulletInBarrel = iGun.getMethod("setBulletInBarrel", ItemStack.class, boolean.class);

			fromLivingEntity = op.getMethod("fromLivingEntity", LivingEntity.class);
			initialData = op.getMethod("initialData");
			draw = op.getMethod("draw", Supplier.class);
			shoot = op.getMethod("shoot", Supplier.class, Supplier.class);
			bolt = op.getMethod("bolt");
			reload = op.getMethod("reload");

			available = true;
		} catch (Throwable t) {
			probeFailure = t;
			available = false;
		}
	}

	/** @return true if the ammo item is the exact type required by the gun */
	public static boolean isAmmoOfGun(ItemStack gun, ItemStack ammo) {
		try {
			if (!isAvailable() || gun == null || ammo == null || ammo.isEmpty())
				return false;
			Object iAmmo = getIAmmoOrNull.invoke(null, ammo);
			if (iAmmo == null)
				return false;
			return (Boolean) isAmmoOfGun.invoke(iAmmo, gun, ammo);
		} catch (Throwable t) {
			return false;
		}
	}

	/** @return true if the item stack is a TACZ gun */
	public static boolean isGun(ItemStack stack) {
		try {
			return isAvailable() && stack != null && !stack.isEmpty() && getIGunOrNull.invoke(null, stack) != null;
		} catch (Throwable t) {
			return false;
		}
	}

	/** @return the IGun instance for the stack, or null */
	private static Object iGun(ItemStack stack) {
		try {
			return isAvailable() && stack != null && !stack.isEmpty() ? getIGunOrNull.invoke(null, stack) : null;
		} catch (Throwable t) {
			return null;
		}
	}

	private static Object operator(LivingEntity entity) {
		try {
			return isAvailable() ? fromLivingEntity.invoke(null, entity) : null;
		} catch (Throwable t) {
			return null;
		}
	}

	/** Prepare a living entity for TACZ gun use (sets the mainhand gun as current) */
	public static void initShooter(LivingEntity entity) {
		Object op = operator(entity);
		if (op == null) return;
		try {
			initialData.invoke(op);
			draw.invoke(op, (Supplier<ItemStack>) () -> entity.getMainHandItem());
		} catch (Throwable t) {
			logOnce(t);
		}
	}

	public static void bolt(LivingEntity entity) {
		Object op = operator(entity);
		if (op == null) return;
		try { bolt.invoke(op); } catch (Throwable t) { logOnce(t); }
	}

	public static void reload(LivingEntity entity) {
		Object op = operator(entity);
		if (op == null) return;
		try { reload.invoke(op); } catch (Throwable t) { logOnce(t); }
	}

	/**
	 * Fire the gun at the given look angles (Minecraft pitch/yRot in degrees).
	 * @return "SUCCESS" on a successful shot
	 */
	public static int getMagCapacity(ItemStack gun) {
		try {
			Object iGun = getIGunOrNull.invoke(null, gun);
			if (iGun == null) return 0;
			Object gunId = iGun.getClass().getMethod("getGunId", ItemStack.class).invoke(iGun, gun);
			Class<?> timeless = Class.forName("com.tacz.guns.api.TimelessAPI", false, TaczGearsInterop.class.getClassLoader());
			Object opt = timeless.getMethod("getCommonGunIndex", gunId.getClass()).invoke(null, gunId);
			if (!(Boolean) opt.getClass().getMethod("isPresent").invoke(opt)) return 0;
			Object gunIndex = opt.getClass().getMethod("get").invoke(opt);
			Object gunData = gunIndex.getClass().getMethod("getGunData").invoke(gunIndex);
			// try attachment-aware
			try {
				Class<?> utils = Class.forName("com.tacz.guns.util.AttachmentDataUtils", false, TaczGearsInterop.class.getClassLoader());
				Method m = utils.getMethod("getAmmoCountWithAttachment", ItemStack.class, gunData.getClass());
				return (Integer) m.invoke(null, gun, gunData);
			} catch (Throwable t) {
				return (Integer) gunData.getClass().getMethod("getAmmoAmount").invoke(gunData);
			}
		} catch (Throwable t) {
			logOnce(t);
			return 0;
		}
	}

	public static long getReloadTimeMs(ItemStack gun) {
		try {
			Object iGun = getIGunOrNull.invoke(null, gun);
			if (iGun == null) return 2000;
			Object gunId = iGun.getClass().getMethod("getGunId", ItemStack.class).invoke(iGun, gun);
			Class<?> timeless = Class.forName("com.tacz.guns.api.TimelessAPI", false, TaczGearsInterop.class.getClassLoader());
			Object opt = timeless.getMethod("getCommonGunIndex", gunId.getClass()).invoke(null, gunId);
			if (!(Boolean) opt.getClass().getMethod("isPresent").invoke(opt)) return 2000;
			Object gunIndex = opt.getClass().getMethod("get").invoke(opt);
			Object gunData = gunIndex.getClass().getMethod("getGunData").invoke(gunIndex);
			Object reloadData = gunData.getClass().getMethod("getReloadData").invoke(gunData);
			Object feed = reloadData.getClass().getMethod("getFeed").invoke(reloadData);
			float emptyTime = (Float) feed.getClass().getMethod("getEmptyTime").invoke(feed);
			return (long) (emptyTime * 1000f);
		} catch (Throwable t) {
			logOnce(t);
			return 2000;
		}
	}

	public static long getShootInterval(LivingEntity shooter, ItemStack gun) {
		try {
			// iGun = IGun.getIGunOrNull(gun)
			Object iGun = getIGunOrNull.invoke(null, gun);
			if (iGun == null) return 300;
			// gunId = iGun.getGunId(gun)
			Object gunId = iGun.getClass().getMethod("getGunId", ItemStack.class).invoke(iGun, gun);
			// TimelessAPI.getCommonGunIndex(gunId)
			Class<?> timeless = Class.forName("com.tacz.guns.api.TimelessAPI", false, TaczGearsInterop.class.getClassLoader());
			Method getCommonGunIndex = timeless.getMethod("getCommonGunIndex", gunId.getClass());
			Object opt = getCommonGunIndex.invoke(null, gunId);
			// Optional.get()
			if (!(Boolean) opt.getClass().getMethod("isPresent").invoke(opt)) return 300;
			Object gunIndex = opt.getClass().getMethod("get").invoke(opt);
			// gunIndex.getGunData()
			Object gunData = gunIndex.getClass().getMethod("getGunData").invoke(gunIndex);
			// fireMode = iGun.getFireMode(gun)
			Object fireMode = iGun.getClass().getMethod("getFireMode", ItemStack.class).invoke(iGun, gun);
			// gunData.getShootInterval(shooter, fireMode, gun)
			long ms = (Long) gunData.getClass().getMethod("getShootInterval", LivingEntity.class, fireMode.getClass(), ItemStack.class).invoke(gunData, shooter, fireMode, gun);
			if (ms <= 0) ms = 300;
			return ms;
		} catch (Throwable t) {
			logOnce(t);
			return 300;
		}
	}

	public static long getShootCoolDown(LivingEntity entity) {
		return 0; // unused now
	}

	public static String shoot(LivingEntity entity, float pitch, float yaw) {
		Object op = operator(entity);
		if (op == null) return "NO_OPERATOR";
		try {
			Object result = shoot.invoke(op, (Supplier<Float>) () -> pitch, (Supplier<Float>) () -> yaw);
			return result == null ? "null" : result.toString();
		} catch (Throwable t) {
			logOnce(t);
			return "ERROR";
		}
	}

	public static void setCurrentAmmoCount(ItemStack gun, int ammoCount) {
		Object gunObj = iGun(gun);
		if (gunObj == null) return;
		try { setCurrentAmmoCount.invoke(gunObj, gun, ammoCount); } catch (Throwable t) { logOnce(t); }
	}

	public static void setBulletInBarrel(ItemStack gun, boolean bulletInBarrel) {
		Object gunObj = iGun(gun);
		if (gunObj == null) return;
		try { setBulletInBarrel.invoke(gunObj, gun, bulletInBarrel); } catch (Throwable t) { logOnce(t); }
	}

	public static int currentAmmo(ItemStack gun) {
		Object gunObj = iGun(gun);
		if (gunObj == null) return 0;
		try { return (Integer) getCurrentAmmoCount.invoke(gunObj, gun); } catch (Throwable t) { return 0; }
	}

	public static boolean bulletInBarrel(ItemStack gun) {
		Object gunObj = iGun(gun);
		if (gunObj == null) return false;
		try { return (Boolean) hasBulletInBarrel.invoke(gunObj, gun); } catch (Throwable t) { return false; }
	}

	/** Load one round from the NPC's inventory into the gun so TACZ can fire it */
	public static boolean loadRound(ItemStack gun) {
		Object gunObj = iGun(gun);
		if (gunObj == null) return false;
		try {
			setBulletInBarrel.invoke(gunObj, gun, true);
			setCurrentAmmoCount.invoke(gunObj, gun, Math.max(1, currentAmmo(gun)));
			return true;
		} catch (Throwable t) {
			logOnce(t);
			return false;
		}
	}

	private static boolean logged;
	private static synchronized void logOnce(Throwable t) {
		if (logged) return;
		logged = true;
		logger.warn("TACZ gears interop call failed", t);
	}
}
