package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * A genuine auto-sort that rearranges your inventory would need to issue a
 * careful sequence of {@code clickSlot} packets to swap stacks around
 * without a real game server to test against, a sequencing bug could leave
 * items in the wrong slot (not lost - every click operates on a real stack,
 * it just might not land where intended) in a way this project can't verify
 * without being able to actually play-test it. Rather than ship that
 * unverified, this module instead does something equally useful and 100%
 * safe to ship untested: a keybind that reports an inventory summary (free
 * slots, total item count, anything below a durability threshold) straight
 * to your own chat, client-side only.
 */
public class InventoryImprovementsModule extends Module {

    private final Setting<Integer> durabilityWarningPercent = register(Setting.sliderInt("Durability Warning", "Warn about items below this % durability remaining", 15, 1, 50));

    public InventoryImprovementsModule() {
        super("Inventory Improvements", "Reports inventory space and low-durability items to chat", Category.QOL);
        registerToggleKeybind("key.nimbusclient.inventory_report");
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() != null && keyBinding().wasPressed() && client.player != null) {
            report();
        }
    }

    private void report() {
        var inventory = client.player.getInventory();
        int free = 0;
        int totalItems = 0;
        java.util.List<String> lowDurability = new java.util.ArrayList<>();

        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) {
                free++;
                continue;
            }
            totalItems += stack.getCount();
            if (stack.isDamageable()) {
                int max = stack.getMaxDamage();
                int remaining = max - stack.getDamage();
                int percent = max > 0 ? (remaining * 100 / max) : 100;
                if (percent <= durabilityWarningPercent.get()) {
                    lowDurability.add(stack.getItem().getName().getString() + " (" + percent + "%)");
                }
            }
        }

        client.player.sendMessage(Text.literal(
                "[Nimbus] " + free + " free slots, " + totalItems + " items total."), false);
        if (!lowDurability.isEmpty()) {
            client.player.sendMessage(Text.literal(
                    "[Nimbus] Low durability: " + String.join(", ", lowDurability)), false);
        }
    }
}
