package com.oxevy.bundle.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.SystemReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.io.PrintWriter;
import java.io.StringWriter;


import java.util.function.Supplier;

@Mixin(SystemReport.class)
public class MixinSystemReport {
    @Unique
    private static final Logger OXEVYBUNDLE_LOGGER = LoggerFactory.getLogger("oxevybundle/crash-details");

    //? if >= 26.3 {
    /*@WrapMethod(method = "setDetail(Ljava/lang/String;Lnet/minecraft/CrashReportDetail;)V")
    private void oxevybundle$detailFailuresWithStackTrace(String key, net.minecraft.CrashReportDetail<Object> detail, Operation<Void> original) {
        String value;
        try {
            value = (String) detail.call();
        } catch (Throwable t) {
            OXEVYBUNDLE_LOGGER.warn("Failed to get system info for {}", key, t);
            value = "ERR " + oxevybundle$stackTrace(t);
        }
        ((SystemReport) (Object) this).setDetail(key, value);
    }
    *///?} else {
    @WrapMethod(method = "setDetail(Ljava/lang/String;Ljava/util/function/Supplier;)V")
    private void oxevybundle$detailFailuresWithStackTrace(String key, Supplier<String> detail, Operation<Void> original) {
        String value;
        try {
            value = detail.get();
        } catch (Throwable t) {
            OXEVYBUNDLE_LOGGER.warn("Failed to get system info for {}", key, t);
            value = "ERR " + oxevybundle$stackTrace(t);
        }
        ((SystemReport) (Object) this).setDetail(key, value);
    }
    //?}

    @Unique
    private static String oxevybundle$stackTrace(Throwable t) {
        StringWriter writer = new StringWriter();
        try (PrintWriter printer = new PrintWriter(writer)) {
            t.printStackTrace(printer);
        }
        return writer.toString().replace("\r\n", "\n").strip().replace("\n", "\n\t\t");
    }
}
