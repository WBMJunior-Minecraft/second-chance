package io.github.wbmjunior.secondchance.menu;

import io.github.wbmjunior.secondchance.compat.Mc;
import io.github.wbmjunior.secondchance.capture.SlotProviders;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * The preview: a plain six-row chest screen, so no client code is needed. The top five rows show the grave's items
 * (they can't be taken one by one); the sixth row has the controls. The player's own inventory below is live.
 */
public class GraveMenu extends ChestMenu {
    public static final int GRID = 45;
    public static final int PREV = 45;
    public static final int INFO = 47;
    public static final int CLAIM = 49;
    public static final int CLOSE = 51;
    public static final int NEXT = 53;

    private final ServerPlayer viewer;
    private final GraveRecord record;
    private final boolean remote;
    private final SimpleContainer view;
    private int page;
    private int ticks;

    private GraveMenu(int id, Inventory inventory, SimpleContainer view, ServerPlayer viewer, GraveRecord record, boolean remote) {
        super(MenuType.GENERIC_9x6, id, inventory, view, 6);
        this.viewer = viewer;
        this.record = record;
        this.remote = remote;
        this.view = view;
        fill();
    }

    public static void open(ServerPlayer player, GraveRecord r, boolean remote) {
        Component title = Component.translatable("second_chance.title", r.ownerName);
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new GraveMenu(id, inv, new SimpleContainer(54), player, r, remote), title));
    }

    public GraveRecord record() {
        return record;
    }

    public int pages() {
        return Math.max(1, (record.items.size() + GRID - 1) / GRID);
    }

    private void fill() {
        if (page >= pages()) page = pages() - 1;
        for (int i = 0; i < GRID; i++) {
            int n = page * GRID + i;
            view.setItem(i, n < record.items.size() ? shown(record.items.get(n)) : ItemStack.EMPTY);
        }
        ItemStack pane = named(new ItemStack(Mc.blackPane()), Component.literal(" "));
        for (int i = GRID; i < 54; i++) view.setItem(i, pane.copy());
        if (page > 0) view.setItem(PREV, named(new ItemStack(Items.ARROW), Component.translatable("second_chance.menu.prev")));
        if (page < pages() - 1) view.setItem(NEXT, named(new ItemStack(Items.ARROW), Component.translatable("second_chance.menu.next")));
        view.setItem(INFO, info());
        view.setItem(CLOSE, named(new ItemStack(Items.BARRIER), Component.translatable("second_chance.menu.close")));
        if (GraveService.mayClaim(viewer, record)) {
            view.setItem(CLAIM, named(new ItemStack(Mc.dye(DyeColor.LIME)), Component.translatable("second_chance.menu.claim").withStyle(ChatFormatting.GREEN)));
        } else {
            long left = GraveService.lockTicksLeft(viewer.level().getServer(), record);
            view.setItem(CLAIM, named(new ItemStack(Mc.dye(DyeColor.GRAY)),
                    Component.translatable("second_chance.menu.locked", GraveService.formatTicks(left)).withStyle(ChatFormatting.GRAY)));
        }
    }

    private static ItemStack shown(SavedStack s) {
        ItemStack copy = s.stack().copy();
        ItemLore lore = copy.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        copy.set(DataComponents.LORE, lore.withLineAdded(plain(Component.translatable("second_chance.menu.from", SlotProviders.describe(s)), ChatFormatting.DARK_GRAY)));
        return copy;
    }

    private ItemStack info() {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        if (record.profile != null) head.set(DataComponents.PROFILE, record.profile);
        named(head, Component.translatable("second_chance.title", record.ownerName).withStyle(ChatFormatting.GOLD));
        List<Component> lines = new ArrayList<>();
        lines.add(plain(Component.translatable("second_chance.menu.contents", record.itemCount(), record.xp), ChatFormatting.GRAY));
        lines.add(plain(Component.translatable("second_chance.menu.where", record.pos.getX(), record.pos.getY(), record.pos.getZ(),
                record.dimension.identifier().toString()), ChatFormatting.GRAY));
        long lock = GraveService.lockTicksLeft(viewer.level().getServer(), record);
        if (lock > 0) {
            lines.add(plain(Component.translatable("second_chance.menu.lock", record.ownerName, GraveService.formatTicks(lock)), ChatFormatting.GRAY));
        }
        if (GraveService.mayClaim(viewer, record)) {
            GraveService.Plan plan = GraveService.plan(viewer, record);
            lines.add(Component.empty());
            lines.add(plain(Component.translatable("second_chance.menu.plan"), ChatFormatting.WHITE));
            if (plan.back() > 0) lines.add(plain(Component.translatable("second_chance.menu.plan.back", plan.back()), ChatFormatting.GREEN));
            if (plan.free() > 0) lines.add(plain(Component.translatable("second_chance.menu.plan.free", plan.free()), ChatFormatting.AQUA));
            if (plan.stay() > 0) lines.add(plain(Component.translatable("second_chance.menu.plan.stay", plan.stay()), ChatFormatting.RED));
            if (record.xp > 0) lines.add(plain(Component.translatable("second_chance.menu.plan.xp", record.xp), ChatFormatting.YELLOW));
        }
        head.set(DataComponents.LORE, new ItemLore(lines));
        return head;
    }

    private static ItemStack named(ItemStack stack, Component name) {
        stack.set(DataComponents.CUSTOM_NAME, plain(name.copy(), null));
        return stack;
    }

    private static Component plain(Component c, ChatFormatting color) {
        MutableComponent m = c.copy().withStyle(s -> s.withItalic(false));
        return color == null ? m : m.withStyle(color);
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (slotIndex >= 0 && slotIndex < 54) {
            if (input == ContainerInput.PICKUP && player == viewer) press(slotIndex);
            return;
        }
        if (input == ContainerInput.QUICK_MOVE) return;
        super.clicked(slotIndex, buttonNum, input, player);
    }

    private void press(int slot) {
        switch (slot) {
            case PREV -> {
                if (page > 0) page--;
                fill();
            }
            case NEXT -> {
                if (page < pages() - 1) page++;
                fill();
            }
            case CLOSE -> viewer.closeContainer();
            case CLAIM -> {
                if (!GraveService.mayClaim(viewer, record)) return;
                GraveService.claim(viewer, record);
                if (record.isEmpty()) viewer.closeContainer();
                else fill();
            }
            default -> {
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != view && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != view && super.canDragTo(slot);
    }

    @Override
    public boolean stillValid(Player player) {
        if (GraveStore.of(viewer.level().getServer()).get(record.id) != record || record.isEmpty()) return false;
        if (!GraveService.mayClaim(viewer, record) && !GraveService.isOp(viewer)) return false;
        if (remote) return true;
        return record.placed && viewer.level().dimension().equals(record.dimension)
                && viewer.distanceToSqr(record.pos.getX() + 0.5, record.pos.getY() + 0.5, record.pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void broadcastChanges() {
        if (++ticks % 10 == 0) fill();
        super.broadcastChanges();
    }
}
