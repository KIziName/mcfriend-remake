package net.fabricmc.fabric.api.message.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;

/**
 * Урезанный шим: из настоящего API нужен только CHAT_MESSAGE. В Forge он
 * поднимается из ServerChatEvent, поэтому PlayerChatMessage строится как
 * системное (без подписи) сообщение, а params приходит null.
 */
public final class ServerMessageEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<ChatMessage> CHAT_MESSAGE = Event.of((List) Bridge.CHAT_MESSAGE);

    public interface ChatMessage {
        void onChatMessage(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound params);
    }
}
