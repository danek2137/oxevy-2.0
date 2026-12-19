package com.oxevy.bundle.mixin.client.access;

import com.mojang.realmsclient.dto.RealmsNotification;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >= 26.3 {
/*@Mixin(RealmsNotification.VisitUrl.class)
public abstract class RealmsVisitUrlAccessor {
    @Accessor("url")
    public abstract java.net.URI oxevybundle$url();
}
*///?} else {
@Mixin(RealmsNotification.VisitUrl.class)
public abstract class RealmsVisitUrlAccessor {
    @Accessor("url")
    public abstract String oxevybundle$url();
}
//?}