package com.oxevy.bundle

import com.oxevy.bundle.client.OxevyBundleSentry
import com.oxevy.bundle.compat.ModConfigDefaults

//? if fabric || ornithe {
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint
//?}

class OxevyBundlePreLaunch
//? if fabric || ornithe {
    : PreLaunchEntrypoint
//?}
{

    //? if fabric || ornithe {
    override
    //?}
    fun onPreLaunch() {
        OxevyBundleSentry.markGameThread()
        OxevyBundleSentry.initialize()
        ModConfigDefaults.apply()
    }

}
