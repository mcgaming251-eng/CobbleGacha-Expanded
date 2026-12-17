package com.cobbleserverutils.machine;

import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.economy.ShopModel67.Wallet;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.server.level.ServerPlayer;

/** Pays from and into a player's wish bank. The bank keeps these steps to itself, and is an older class on Fabric. */
final class CompanionMoney {
    private CompanionMoney() {}

    private static Object call(String name, Class<?>[] types, Object... values) {
        try {
            var method = Economy67.class.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method.invoke(null, values);
        } catch (InvocationTargetException failed) {
            if (failed.getCause() instanceof RuntimeException refused) throw refused;
            throw new IllegalStateException(failed.getCause());
        } catch (ReflectiveOperationException missing) {
            throw new IllegalStateException("The wish bank cannot be reached", missing);
        }
    }

    static long balance(ServerPlayer player, String currency) { return Economy67.balance(player, currency); }

    /** False when the player cannot afford it; then nothing was taken. */
    static boolean take(ServerPlayer player, String currency, int amount) {
        if (amount < 0) throw new IllegalArgumentException("The price is not valid.");
        if (amount == 0) return true;
        if (currency.equals("WISHSTONE")) return change(player, currency, -amount);
        return (boolean) call("pay", new Class<?>[] {ServerPlayer.class, String.class, int.class}, player, currency, amount);
    }

    static void give(ServerPlayer player, String currency, int amount) {
        if (amount < 0) throw new IllegalArgumentException("The amount is not valid.");
        if (amount > 0) change(player, currency, amount);
    }

    private static boolean change(ServerPlayer player, String currency, int by) {
        var wallet = (Wallet) call("wallet", new Class<?>[] {ServerPlayer.class}, player);
        long old = (long) call("get", new Class<?>[] {Wallet.class, String.class}, wallet, currency);
        if (old + by < 0) return false;
        var set = new Class<?>[] {Wallet.class, String.class, long.class};
        call("set", set, wallet, currency, old + by);
        try {
            call("save", new Class<?>[] {ServerPlayer.class, Wallet.class}, player, wallet);
        } catch (RuntimeException failed) {
            call("set", set, wallet, currency, old);
            throw failed;
        }
        return true;
    }
}
