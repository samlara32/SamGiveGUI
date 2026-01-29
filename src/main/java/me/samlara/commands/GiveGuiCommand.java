package me.samlara.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import me.samlara.gui.GiveGuiPage;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

@SuppressWarnings("removal")
public class GiveGuiCommand extends CommandBase {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public GiveGuiCommand() {
        super("givegui", "Open the give GUI");
        addAliases("ggui");
    }

    @Override
    protected void executeSync(@NonNullDecl CommandContext commandContext) {
        if (!commandContext.isPlayer()) {
            commandContext.sendMessage(Message.raw("This command can only be used by a player."));
            return;
        }

        Player player = commandContext.senderAs(Player.class);

        LOGGER.at(java.util.logging.Level.INFO).log("/givegui invoked by %s", player.getDisplayName());
        PlayerRef playerRef = player.getPlayerRef();
        Ref<EntityStore> ref = java.util.Objects.requireNonNull(
                playerRef.getReference(),
                "Player is not in a world."
        );

        Store<EntityStore> store = ref.getStore();
        EntityStore entityStore = store.getExternalData();

        World world = entityStore.getWorld();
        world.execute(() -> player.getPageManager().openCustomPage(ref, store, new GiveGuiPage(playerRef)));
    }
}
