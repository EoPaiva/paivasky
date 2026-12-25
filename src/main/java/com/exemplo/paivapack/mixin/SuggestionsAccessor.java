package com.exemplo.paivapack.mixin;

import java.util.List;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CommandSuggestions.class)
public interface SuggestionsAccessor {
    @Accessor("suggestions") CommandSuggestions.SuggestionsList paivapack$list();

    @Accessor("commandUsage") List<FormattedCharSequence> paivapack$usage();
}
