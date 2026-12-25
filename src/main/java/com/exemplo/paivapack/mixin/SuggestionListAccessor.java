package com.exemplo.paivapack.mixin;

import com.mojang.brigadier.suggestion.Suggestion;
import java.util.List;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.renderer.Rect2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CommandSuggestions.SuggestionsList.class)
public interface SuggestionListAccessor {
    @Accessor("rect") Rect2i paivapack$rect();

    @Accessor("suggestionList") List<Suggestion> paivapack$all();

    @Accessor("offset") int paivapack$offset();

    @Accessor("offset") void paivapack$offset(int offset);

    @Accessor("current") int paivapack$current();
}
