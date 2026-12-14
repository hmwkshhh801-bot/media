package com.example.wasaeti.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Compose hands us a context that may be a wrapper, so walk up until the activity
 * is found. Returns null in previews and in any non-activity host.
 */
fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
