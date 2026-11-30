package com.eventia.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri


fun openExternalMaps(context: Context, lat: Double?, lng: Double?, label: String, address: String?): Boolean {
    val uri = when {
        lat != null && lng != null && com.eventia.app.core.common.GeoUtils.isValid(lat, lng) ->
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        !address.isNullOrBlank() -> Uri.parse("geo:0,0?q=${Uri.encode(address)}")
        else -> return false
    }
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
