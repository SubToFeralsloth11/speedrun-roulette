package dev.roulette;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Icon grid for picking any item to obtain, or any mob to kill / be killed by, as the next challenge. */
public class CustomPickScreen extends Screen {
    enum Mode {
        OBTAIN("Obtain item", "§bPick an item to race for"),
        KILL("Kill mob", "§cPick a mob to kill"),
        KILLED_BY("Be killed by mob", "§dPick a mob to be killed by");
        final String tab, hint;
        Mode(String tab, String hint) { this.tab = tab; this.hint = hint; }
    }

    /** One grid cell: the icon, its display name and the target (Item or EntityType). */
    record Entry(ItemStack icon, String name, String search, Object target) {}

    static final int CELL = 20, TOP = 66;
    private static List<Entry> items, mobs;
    private static Mode mode = Mode.OBTAIN;

    private final @Nullable Screen parent;
    private final List<Entry> shown = new ArrayList<>();
    private final List<Button> tabs = new ArrayList<>();
    private EditBox search;
    private double scroll;
    private int gx, cols, rows;

    public CustomPickScreen(@Nullable Screen parent) { super(Component.literal("Custom Challenge")); this.parent = parent; }

    static List<Entry> items() {
        if (items == null) {
            items = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                ItemStack s = new ItemStack(item);
                String name = s.getHoverName().getString();
                items.add(new Entry(s, name, (name + " " + BuiltInRegistries.ITEM.getKey(item).getPath()).toLowerCase(Locale.ROOT), item));
            }
        }
        return items;
    }

    /** Every mob that has a spawn egg, using the egg as its icon. */
    static List<Entry> mobs() {
        if (mobs == null) {
            mobs = new ArrayList<>();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                SpawnEggItem.byId(type).ifPresent(egg -> {
                    String name = type.getDescription().getString();
                    mobs.add(new Entry(new ItemStack(egg.value()), name,
                            (name + " " + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).toLowerCase(Locale.ROOT), type));
                });
            }
            mobs.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        }
        return mobs;
    }

    @Override protected void init() {
        tabs.clear();
        // Back button on the left, the three tabs share the rest of the top row.
        int tw = Math.min(110, (width - 64) / 3), tx = Math.max(50, width / 2 - (tw * 3 + 8) / 2);
        for (Mode m : Mode.values()) {
            Button b = Button.builder(Component.literal(m.tab), btn -> { mode = m; scroll = 0; refilter(); updateTabs(); })
                    .bounds(tx + m.ordinal() * (tw + 4), 6, tw, 20).build();
            tabs.add(addRenderableWidget(b));
        }
        String prev = search == null ? "" : search.getValue();
        int sw = Math.min(200, width - 12);
        search = new EditBox(font, width / 2 - sw / 2, 30, sw, 18, Component.literal("Search"));
        search.setHint(Component.literal("§7Search..."));
        search.setValue(prev);
        search.setResponder(s -> { scroll = 0; refilter(); });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(6, 6, 40, 20).build());
        setInitialFocus(search);
        cols = Math.max(1, (width - 20) / CELL);
        gx = (width - cols * CELL) / 2;
        refilter();
        updateTabs();
    }

    void updateTabs() { for (int i = 0; i < tabs.size(); i++) tabs.get(i).active = i != mode.ordinal(); }

    void refilter() {
        shown.clear();
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        for (Entry e : mode == Mode.OBTAIN ? items() : mobs()) if (q.isEmpty() || e.search.contains(q)) shown.add(e);
        rows = (shown.size() + cols - 1) / cols;
    }

    int gridBottom() { return height - 6; }
    double maxScroll() { return Math.max(0, rows * CELL - (gridBottom() - TOP)); }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - sy * CELL * 2));
        return true;
    }

    @Nullable Entry hit(double mx, double my) {
        if (my < TOP || my >= gridBottom() || mx < gx || mx >= gx + cols * CELL) return null;
        int col = (int) ((mx - gx) / CELL), row = (int) ((my - TOP + scroll) / CELL);
        int idx = row * cols + col;
        return idx >= 0 && idx < shown.size() ? shown.get(idx) : null;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (super.mouseClicked(e, dbl)) return true;
        Entry en = hit(e.x(), e.y());
        if (en == null) return false;
        if (!RunManager.modEnabled) return true;
        RouletteClient.pick(challengeFor(en));
        minecraft.gui.setScreen(null);
        return true;
    }

    static Challenge challengeFor(Entry e) {
        return switch (mode) {
            case OBTAIN -> Challenges.obtainOf((Item) e.target, e.name, 2);
            case KILL -> Challenges.killOf((EntityType<?>) e.target, e.name, 2);
            case KILLED_BY -> Challenges.killedByOf((EntityType<?>) e.target, e.name, 2);
        };
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        String hint = RunManager.modEnabled ? mode.hint + " §8(" + shown.size() + ")" : "§cRoulette is OFF: turn it on to play";
        g.centeredText(font, hint, width / 2, 52, 0xFFFFFFFF);
        int bottom = gridBottom();
        g.fill(gx - 3, TOP - 3, gx + cols * CELL + 3, bottom + 2, 0x60000000);
        g.enableScissor(gx - 3, TOP - 2, gx + cols * CELL + 3, bottom + 1);
        Entry hover = hit(mx, my);
        int first = (int) (scroll / CELL) * cols;
        for (int i = Math.max(0, first); i < shown.size(); i++) {
            int x = gx + (i % cols) * CELL, y = TOP + (i / cols) * CELL - (int) scroll;
            if (y > bottom) break;
            Entry en = shown.get(i);
            if (en == hover) g.fill(x, y, x + CELL - 1, y + CELL - 1, 0x80FFFFFF);
            g.item(en.icon, x + 2, y + 2);
        }
        g.disableScissor();
        if (shown.isEmpty()) g.centeredText(font, "§7Nothing matches", width / 2, TOP + 20, 0xFFFFFFFF);
        if (hover != null) {
            String verb = switch (mode) { case OBTAIN -> "§bObtain "; case KILL -> "§cKill "; case KILLED_BY -> "§dGet killed by "; };
            g.setComponentTooltipForNextFrame(font, List.of(Component.literal(verb + "§f" + hover.name), Component.literal("§eClick to play now")), mx, my);
        }
    }
}
