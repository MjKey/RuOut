package ru.mjkey.mixin.client;

import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mjkey.config.CustomTranslationManager;

@Mixin(ClientLanguage.class)
public class ClientLanguageMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void ruout$onClientLanguageInit(CallbackInfo ci) {
        CustomTranslationManager.applyToLanguage((Language) (Object) this);
    }
}
