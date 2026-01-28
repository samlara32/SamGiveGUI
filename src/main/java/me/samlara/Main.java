package me.samlara;

import com.hypixel.hytale.server.core.command.system.CommandRegistry;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import me.samlara.commands.GiveGuiCommand;
import me.samlara.gui.PlayerDirectory;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;


@SuppressWarnings("unused")
public class Main extends JavaPlugin {
    public Main(@NonNullDecl JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        CommandRegistry commandRegistry = this.getCommandRegistry();
        commandRegistry.registerCommand(new GiveGuiCommand());

        this.getEventRegistry().registerGlobal(PlayerConnectEvent.class,
                event -> PlayerDirectory.add(event.getPlayerRef()));
        this.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class,
                event -> PlayerDirectory.remove(event.getPlayerRef()));
    }
}
