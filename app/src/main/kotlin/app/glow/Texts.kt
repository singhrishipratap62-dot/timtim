package app.glow

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.util.Locale

/** Set once in [App.onCreate], before anything can ask for a text. */
internal lateinit var theApp: App

/** A text in the app's language. One way for screens, notifications, the widget and the share picture alike. */
fun tr(@StringRes id: Int, vararg args: Any): String = if (args.isEmpty()) theApp.getString(id) else theApp.getString(id, *args)

fun trn(@PluralsRes id: Int, n: Int): String = theApp.resources.getQuantityString(id, n, n)

/** The language the texts are really in, for day names. A phone set to a language we don't have gets English for both. */
fun locale(): Locale = Locale.forLanguageTag(tr(R.string.lang))
