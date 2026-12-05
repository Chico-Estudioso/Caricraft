package com.chicoestudioso.caricraft.server.ranch;

import com.chicoestudioso.caricraft.CaricraftMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lee la configuración de PastureLoot (el mod del modpack que hace soltar objetos a los Pokémon de los ranchos) por su API
 * pública: ritmo por hora, extra por amistad y filtro de objetos. Se lee por reflexión para no depender de PastureLoot al
 * compilar: si no está instalado o cambia su API, el Recolector solo recoge del suelo y no calcula nada en ausencia (sin
 * PastureLoot los ranchos no sueltan nada, así que inventar botín al volver no tendría sentido).
 *
 * <p>Las reglas del archivo {@code pastureloot-overrides.toml} no se aplican al cálculo en ausencia.
 */
public final class PastureLootBridge {
    private static final String MOD_ID = "pastureloot";
    private static boolean resolved;
    private static Method settings;
    private static Method dropsPerHour;
    private static Method friendshipMaxBonus;
    private static Method itemFilter;
    private static Method allows;

    /** Lo que importa de la configuración de PastureLoot ahora mismo. */
    public record Settings(double dropsPerHour, double friendshipMaxBonus, Object filter) {
        /** Si PastureLoot dejaría caer ese objeto (su lista negra o blanca, por id o por etiqueta). */
        public boolean allows(Item item) {
            if (filter == null || allows == null) {
                return true;
            }
            Holder.Reference<Item> holder = item.builtInRegistryHolder();
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            Set<String> tags = holder.tags().map(tag -> tag.location().toString()).collect(Collectors.toSet());
            try {
                return (Boolean) allows.invoke(filter, id, (Collection<String>) tags);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return true;
            }
        }
    }

    private PastureLootBridge() {
    }

    /** Si PastureLoot está instalado (aunque su API no se haya podido leer). */
    public static boolean installed() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }

    /** La configuración actual de PastureLoot, o {@code null} si no está o no se puede leer. */
    public static Settings settings() {
        if (!resolve()) {
            return null;
        }
        try {
            Object current = settings.invoke(null);
            if (current == null) {
                return null;
            }
            double rate = (Double) dropsPerHour.invoke(current);
            double bonus = (Double) friendshipMaxBonus.invoke(current);
            Object filter = itemFilter == null ? null : itemFilter.invoke(null);
            return new Settings(rate, bonus, filter);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static synchronized boolean resolve() {
        if (resolved) {
            return settings != null;
        }
        resolved = true;
        if (!installed()) {
            return false;
        }
        try {
            Class<?> main = Class.forName("com.dremixam.pastureloot.PastureLoot");
            Method settingsMethod = main.getMethod("settings");
            Class<?> settingsType = settingsMethod.getReturnType();
            dropsPerHour = settingsType.getMethod("dropsPerHour");
            friendshipMaxBonus = settingsType.getMethod("friendshipMaxBonus");
            try {
                itemFilter = main.getMethod("itemFilter");
                allows = itemFilter.getReturnType().getMethod("allows", String.class, Collection.class);
            } catch (NoSuchMethodException e) {
                itemFilter = null;
                allows = null;
            }
            settings = settingsMethod;
            CaricraftMod.LOGGER.info("Recolector del rancho: ritmo y filtro de PastureLoot leídos.");
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            CaricraftMod.LOGGER.warn("Recolector del rancho: no se pudo leer la API de PastureLoot; no se calculará el botín en ausencia.", e);
            return false;
        }
    }
}
