package tfcvcam;

import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

/** Runs cam.txt in the game folder: "run <command>", "wait <ticks>", "shot <name>", "quit". */
@Mod("tfcvcam")
public class Cam {
    List<String> steps;
    int at, wait = 200;

    public Cam() {
        MinecraftForge.EVENT_BUS.addListener(this::tick);
    }

    void log(String s) {
        try { Files.writeString(Path.of("cam.log"), s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (Exception ignored) { }
    }

    void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (steps == null) {
            try { steps = Files.readAllLines(Path.of("cam.txt")); } catch (Exception x) { steps = List.of(); }
            mc.options.pauseOnLostFocus = false;
            mc.options.hideGui = true;
            log("in world, fps " + mc.getFps());
        }
        if (mc.screen instanceof PauseScreen || mc.screen instanceof ChatScreen) mc.setScreen(null);
        if (wait-- > 0 || at >= steps.size()) return;
        String s = steps.get(at++).trim();
        wait = 2;
        if (s.startsWith("run ")) {
            var srv = mc.getSingleplayerServer();
            String c = s.substring(4);
            srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(srv.getPlayerList().getPlayers().get(0)).withPermission(4), c));
        } else if (s.startsWith("wait ")) wait = Integer.parseInt(s.substring(5));
        else if (s.startsWith("shot ")) {
            Screenshot.grab(mc.gameDirectory, s.substring(5) + ".png", mc.getMainRenderTarget(), m -> log(m.getString()));
            log("shot " + s.substring(5) + " fps " + mc.getFps() + " pos " + mc.player.blockPosition().toShortString() + " screen " + mc.screen);
        } else if (s.equals("gui")) mc.options.hideGui = false;
        else if (s.equals("quit")) { log("quit"); mc.stop(); }
    }
}
