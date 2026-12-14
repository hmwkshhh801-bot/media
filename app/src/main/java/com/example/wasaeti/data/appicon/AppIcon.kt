package com.example.wasaeti.data.appicon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.wasaeti.R

/**
 * Which icon the home screen shows.
 *
 * Each choice is its own launcher entry (an alias in the manifest), and only one of them is
 * enabled at a time. The chosen one is switched on before the others are switched off, so
 * the phone never ends up with no launcher entry at all. The choice is stored in the app's
 * own preferences, so it survives a restart.
 *
 * The pictures are the ones he supplied, used as they are: no recolouring, no cropping and
 * no re-scaling, so every icon keeps its own shape.
 */
object AppIcon {

    const val CLASSIC = "classic"

    /** Every choice, in the order he sent them, with the name shown under each. */
    val choices: List<Choice> = listOf(
        Choice(CLASSIC, ".IconClassic", R.drawable.ic_launcher_foreground, R.string.icon_classic, R.string.icon_classic_en),
        Choice("facebook", ".IconFacebook", R.drawable.icon_facebook, R.string.icon_facebook, R.string.icon_facebook_en),
        Choice("messenger", ".IconMessenger", R.drawable.icon_messenger, R.string.icon_messenger, R.string.icon_messenger_en),
        Choice("whatsapp", ".IconWhatsapp", R.drawable.icon_whatsapp, R.string.icon_whatsapp, R.string.icon_whatsapp_en),
        Choice("calculator", ".IconCalculator", R.drawable.icon_calculator, R.string.icon_calculator, R.string.icon_calculator_en),
        Choice("clock", ".IconClock", R.drawable.icon_clock, R.string.icon_clock, R.string.icon_clock_en),
        Choice("calendar", ".IconCalendar", R.drawable.icon_calendar, R.string.icon_calendar, R.string.icon_calendar_en),
        Choice("contacts", ".IconContacts", R.drawable.icon_contacts, R.string.icon_contacts, R.string.icon_contacts_en),
        Choice("notes", ".IconNotes", R.drawable.icon_notes, R.string.icon_notes, R.string.icon_notes_en),
        Choice("chatgpt", ".IconChatgpt", R.drawable.icon_chatgpt, R.string.icon_chatgpt, R.string.icon_chatgpt_en),
        Choice("files", ".IconFiles", R.drawable.icon_files, R.string.icon_files, R.string.icon_files_en),
    )

    data class Choice(
        val id: String,
        val alias: String,
        val preview: Int,
        val label: Int,
        val labelEnglish: Int,
    )

    private const val KEY = "app_icon"

    fun current(context: Context): String =
        context.getSharedPreferences("app_icon", Context.MODE_PRIVATE)
            .getString(KEY, CLASSIC)
            ?.takeIf { id -> choices.any { it.id == id } }
            ?: CLASSIC

    fun apply(context: Context, id: String) {
        val chosen = choices.firstOrNull { it.id == id } ?: return
        val pm = context.packageManager
        val packageName = context.packageName
        // Enable first: if this fails the old icon is still there.
        runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(packageName, packageName + chosen.alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }.onFailure { return }
        choices.filter { it.id != id }.forEach { other ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(packageName, packageName + other.alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
        context.getSharedPreferences("app_icon", Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, id)
            .apply()
    }
}
