package me.alpha432.oxevy.util;

import dev.cattyn.catformat.CatFormat;
//? if < 26.3 {
import dev.cattyn.catformat.fabric.FabricCatFormat;
//?} else {
/*import dev.cattyn.catformat.CatFormatImpl;
import dev.cattyn.catformat.text.TextWrapper;
import net.minecraft.network.chat.Component;
*///?}
import me.alpha432.oxevy.Oxevy;
import net.minecraft.network.chat.MutableComponent;

public final class TextUtil {
    private static CatFormat<MutableComponent> formatter;

    private TextUtil() {
        throw new AssertionError("Can't create an instance of utility class");
    }

    public static void init() {
        if (formatter != null) throw new IllegalStateException("Formatter is already initialized");
        //? if < 26.3 {
        formatter = new FabricCatFormat(true);
        //?} else {
        /*formatter = new CatFormatImpl<>(new TextWrapper<MutableComponent>() {
            @Override public MutableComponent colored(MutableComponent text, int color) { return text.withColor(color); }
            @Override public MutableComponent concat(MutableComponent a, MutableComponent b) { return a.append(b); }
            @Override public MutableComponent modify(MutableComponent text, int modifier) { return text; }
            @Override public MutableComponent newText(String text) { return Component.literal(text); }
        });
        *///?}
        initColors();
    }

    public static MutableComponent text(String content, Object... obj) {
        if (obj == null || obj.length == 0) {
            return formatter.format(content);
        }
        return formatter.format(content, obj);
    }

    public static CatFormat<MutableComponent> getFormatter() {
        return formatter;
    }

    private static void initColors() {
        formatter.add("global", () -> Oxevy.colorManager.getColorAsInt());
    }
}
