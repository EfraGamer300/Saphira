package dev.EfraGroup.saphira.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Ponte opcional com o WolfPlugin (sem dependencia de compilacao).
 *
 * <p>Quando o WolfPlugin esta instalado, o handshake dele descobre quem tem o
 * WolfMOD com o pack atual em cache; o envio no join espera a Etapa de graca
 * ({@code resource-pack.mod-handshake-grace-ticks}) e pula o push vanilla
 * para esses jogadores (sem prompt, sem reload). Sem o WolfPlugin, tudo se
 * comporta como antes.</p>
 */
public final class WolfBridge {

    private static volatile boolean lookedUp;
    private static volatile Method isModPackCurrent;

    private WolfBridge() {
    }

    public static boolean isAvailable() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("WolfPlugin");
        return plugin != null && plugin.isEnabled();
    }

    /**
     * {@code true} se o WolfMOD do jogador confirmou ja ter o pack desse
     * SHA-1 aplicado. Qualquer falha (sem WolfPlugin, metodo ausente, etc.)
     * retorna {@code false} = fluxo vanilla normal.
     */
    public static boolean isModPackCurrent(Player player, String sha1Hex) {
        try {
            Method method = method();
            if (method == null || player == null || sha1Hex == null) {
                return false;
            }
            Object result = method.invoke(null, player, sha1Hex);
            return result instanceof Boolean value && value;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static synchronized Method method() {
        if (!lookedUp) {
            lookedUp = true;
            try {
                Plugin plugin = Bukkit.getPluginManager().getPlugin("WolfPlugin");
                if (plugin != null && plugin.isEnabled()) {
                    isModPackCurrent = plugin.getClass().getMethod(
                            "isModPackCurrent", Player.class, String.class);
                }
            } catch (Throwable ignored) {
                isModPackCurrent = null;
            }
        }
        return isModPackCurrent;
    }
}
