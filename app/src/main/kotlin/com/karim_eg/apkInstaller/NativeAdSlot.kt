package com.karim_eg.apkInstaller

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView


/**
 * @param compact the short strip used inside a list row and above the Install button: one line, no
 * body, no media, and shorter than a standard button.
 */
@Composable
fun NativeAdSlot(arabic: Boolean, dark: Boolean, unitId: String, compact: Boolean = false) {
    val ctx = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(unitId) {
        val loader = AdLoader.Builder(ctx, unitId)
            .forNativeAd { loaded -> ad?.destroy(); ad = loaded }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(e: LoadAdError) {
                    ad = null
                }
            })
            .build()
        // Personalised once consent allows it, non-personalised ("npa") until then. See AdConsent.adRequest().
        loader.loadAd(AdConsent.adRequest())
        onDispose { ad?.destroy(); ad = null }
    }
    val current = ad ?: return
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { if (compact) buildCompactView(it, dark, arabic) else buildView(it, dark, arabic) },
        update = { if (compact) bindCompact(it, current) else bind(it, current) },
    )
}

/**
 * The compact form: icon, one headline line, the call to action and the "Ad" badge in a single row.
 * It stays under the height of the app's 56dp buttons and carries no media, so it can sit between a
 * list's rows or right above the Install button without pushing anything around.
 */
private fun buildCompactView(c: Context, dark: Boolean, arabic: Boolean): NativeAdView {
    val card = if (dark) "#1B1F29".toColorInt() else "#F1F3F8".toColorInt()
    val text = if (dark) "#ECEEF5".toColorInt() else "#14171F".toColorInt()
    val primary = if (dark) "#3DDC84".toColorInt() else "#00794A".toColorInt()
    val onPrimary = if (dark) "#002111".toColorInt() else Color.WHITE
    val amber = "#3DDC84".toColorInt()

    val root = NativeAdView(c)
    root.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
    root.layoutDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    root.background =
        GradientDrawable().apply { setColor(card); cornerRadius = dp(c, 14).toFloat() }

    val row = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6))
    }
    val icon = ImageView(c).apply {
        layoutParams = LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)); adjustViewBounds = true
    }
    val headline = TextView(c).apply {
        setTextColor(text); setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        setPadding(dp(c, 8), 0, dp(c, 8), 0)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    val cta = TextView(c).apply {
        setTextColor(onPrimary); setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        maxWidth = dp(c, 92)
        setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4))
        background = GradientDrawable().apply { setColor(primary); cornerRadius = dp(c, 10).toFloat() }
    }
    val badge = TextView(c).apply {
        this.text = if (arabic) "إعلان" else "Ad"
        setTextColor("#2B1A00".toColorInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        setPadding(dp(c, 6), dp(c, 1), dp(c, 6), dp(c, 1))
        background = GradientDrawable().apply { setColor(amber); cornerRadius = dp(c, 6).toFloat() }
    }
    row.addView(icon); row.addView(headline); row.addView(cta); row.addView(badge)
    root.addView(row)
    root.iconView = icon; root.headlineView = headline; root.callToActionView = cta
    return root
}

private fun bindCompact(v: NativeAdView, ad: NativeAd) {
    (v.headlineView as TextView).text = ad.headline
    (v.iconView as ImageView).apply {
        val d = ad.icon?.drawable
        if (d != null) {
            setImageDrawable(d); visibility = View.VISIBLE
        } else visibility = View.GONE
    }
    (v.callToActionView as TextView).apply {
        val t = ad.callToAction
        if (t.isNullOrBlank()) {
            visibility = View.GONE
        } else {
            text = t; visibility = View.VISIBLE
        }
    }
    v.setNativeAd(ad)
}

private fun dp(c: Context, v: Int) =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), c.resources.displayMetrics)
        .toInt()

private fun buildView(c: Context, dark: Boolean, arabic: Boolean): NativeAdView {
    val card = if (dark) "#14171F".toColorInt() else Color.WHITE
    val text = if (dark) "#ECEEF5".toColorInt() else "#14171F".toColorInt()
    val sub = if (dark) "#9AA1B5".toColorInt() else "#5B6070".toColorInt()
    val primary = if (dark) "#3DDC84".toColorInt() else "#00794A".toColorInt()
    val onPrimary = if (dark) "#002111".toColorInt() else Color.WHITE
    val amber = "#3DDC84".toColorInt()

    val root = NativeAdView(c)
    root.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
    root.layoutDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    root.background =
        GradientDrawable().apply { setColor(card); cornerRadius = dp(c, 24).toFloat() }
    val col = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; setPadding(
        dp(c, 16),
        dp(c, 16),
        dp(c, 16),
        dp(c, 16)
    )
    }

    val header = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
    }
    val icon = ImageView(c).apply {
        layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)); adjustViewBounds = true
    }
    val titles = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            .apply { marginStart = dp(c, 12); marginEnd = dp(c, 8) }
    }
    val headline = TextView(c).apply {
        setTextColor(text); setTextSize(
        TypedValue.COMPLEX_UNIT_SP,
        16f
    ); setTypeface(typeface, android.graphics.Typeface.BOLD); maxLines = 2
    }
    val advertiser = TextView(c).apply {
        setTextColor(sub); setTextSize(
        TypedValue.COMPLEX_UNIT_SP,
        12f
    ); maxLines = 1
    }
    titles.addView(headline); titles.addView(advertiser)
    val badge = TextView(c).apply {
        this.text = if (arabic) "إعلان" else "Ad"
        setTextColor("#2B1A00".toColorInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2))
        background = GradientDrawable().apply { setColor(amber); cornerRadius = dp(c, 8).toFloat() }
    }
    header.addView(icon); header.addView(titles); header.addView(badge)

    val body = TextView(c).apply {
        setTextColor(sub); setTextSize(
        TypedValue.COMPLEX_UNIT_SP,
        14f
    ); maxLines = 3; setPadding(0, dp(c, 12), 0, 0)
    }
    val media = MediaView(c).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 170))
            .apply { topMargin = dp(c, 12) }
    }
    val cta = Button(c).apply {
        isAllCaps = false; setTextColor(onPrimary)
        background =
            GradientDrawable().apply { setColor(primary); cornerRadius = dp(c, 16).toFloat() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 48))
            .apply { topMargin = dp(c, 12) }
    }
    col.addView(header); col.addView(body); col.addView(media); col.addView(cta)
    root.addView(col)
    root.iconView = icon; root.headlineView = headline; root.advertiserView = advertiser
    root.bodyView = body; root.mediaView = media; root.callToActionView = cta
    return root
}

private fun bind(v: NativeAdView, ad: NativeAd) {
    (v.headlineView as TextView).text = ad.headline
    (v.advertiserView as TextView).apply {
        text = ad.advertiser ?: ""; visibility =
        if (ad.advertiser == null) View.GONE else View.VISIBLE
    }
    (v.bodyView as TextView).apply {
        text = ad.body ?: ""; visibility = if (ad.body == null) View.GONE else View.VISIBLE
    }
    (v.iconView as ImageView).apply {
        val d = ad.icon?.drawable
        if (d != null) {
            setImageDrawable(d); visibility = View.VISIBLE
        } else visibility = View.GONE
    }
    (v.callToActionView as Button).apply {
        text = ad.callToAction ?: ""; visibility =
        if (ad.callToAction == null) View.GONE else View.VISIBLE
    }
    v.mediaView?.mediaContent = ad.mediaContent
    v.setNativeAd(ad)
}
