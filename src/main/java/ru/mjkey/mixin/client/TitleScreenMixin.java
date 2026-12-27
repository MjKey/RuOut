package ru.mjkey.mixin.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mjkey.client.gui.RuOutEditorScreen;
import ru.mjkey.config.CustomTranslationManager;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void ruout$ensureTranslationsApplied(CallbackInfo ci) {
        CustomTranslationManager.applyToLanguage();
        CustomTranslationManager.patchMatchOutcomes();
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void ruout$addTranslationEditorButton(CallbackInfo ci) {
        int buttonWidth = 110;
        int buttonHeight = 20;
        int x = this.width - buttonWidth - 8;
        int y = 8;

        Button editorBtn = Button.builder(
                Component.literal("Перевод Draftout"),
                btn -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new RuOutEditorScreen(this));
                    }
                }
        )
        .bounds(x, y, buttonWidth, buttonHeight)
        .tooltip(Tooltip.create(Component.literal("Открыть внутриигровой редактор перевода Draftout")))
        .build();

        this.addRenderableWidget(editorBtn);
    }
}
