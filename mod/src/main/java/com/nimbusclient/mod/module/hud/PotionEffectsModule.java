package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

public class PotionEffectsModule extends HudModule {

    public PotionEffectsModule() {
        super("Potion Effects", "Shows active potion effects and their remaining duration", 4, 100);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        int line = 0;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            String name;
            try {
                name = effect.getEffectType().value().getName().getString();
            } catch (RuntimeException e) {
                // Defensive: the status-effect registry wrapper has shifted shape across
                // recent versions. Fall back to the translation key rather than crash the HUD.
                name = effect.getTranslationKey();
            }

            int seconds = effect.getDuration() / 20;
            String amplifier = effect.getAmplifier() > 0 ? " " + romanNumeral(effect.getAmplifier() + 1) : "";
            String text = String.format("%s%s (%02d:%02d)", name, amplifier, seconds / 60, seconds % 60);

            drawLine(context, text, x, y + line * lineHeight(), color);
            line++;
        }
    }

    private String romanNumeral(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }
}
