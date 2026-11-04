package com.cobbleserverutils.platform.client.message.v1;
import net.minecraft.network.chat.Component;import com.cobbleserverutils.platform.event.Event;
public final class ClientReceiveMessageEvents{public interface AllowGame{boolean allowReceiveGameMessage(Component message,boolean overlay);}public static final Event<AllowGame> ALLOW_GAME=new Event<>(AllowGame.class);}