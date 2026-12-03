package com.karim_eg.installer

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.fillMaxWidth
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.karim_eg.apkInstaller.BuildConfig

/** One native ad, drawn in the app's own colors. Nothing is shown until an ad has loaded. */
@Composable
fun NativeAdSlot(arabic: Boolean, dark: Boolean) {
    val ctx = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(Unit) {
        val loader = AdLoader.Builder(ctx, BuildConfig.NATIVE_AD_UNIT_ID)
            .forNativeAd { loaded -> ad?.destroy(); ad = loaded }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(e: LoadAdError) { ad = null }
            })
            .build()
        loader.loadAd(AdRequest.Builder().build())
        onDispose { ad?.destroy(); ad = null }
    }
    val current = ad ?: return
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { buildView(it, dark, arabic) },
        update = { bind(it as NativeAdView, current) },
    )
}

private fun dp(c: Context, v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), c.resources.displayMetrics).toInt()

private fun buildView(c: Context, dark: Boolean, arabic: Boolean): NativeAdView {
    val card = if (dark) Color.parseColor("#171A23") else Color.WHITE
    val text = if (dark) Color.parseColor("#E6E8F2") else Color.parseColor("#181B26")
    val sub = if (dark) Color.parseColor("#B0B5CC") else Color.parseColor("#515670")
    val primary = if (dark) Color.parseColor("#9DB0FF") else Color.parseColor("#3B5BDB")
    val onPrimary = if (dark) Color.parseColor("#0E1A55") else Color.WHITE
    val amber = Color.parseColor("#F59F00")

    val root = NativeAdView(c)
    root.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    root.layoutDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    root.background = GradientDrawable().apply { setColor(card); cornerRadius = dp(c, 24).toFloat() }
    val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16)) }

    val header = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    val icon = ImageView(c).apply { layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)); adjustViewBounds = true }
    val titles = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(c, 12); marginEnd = dp(c, 8) }
    }
    val headline = TextView(c).apply { setTextColor(text); setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); setTypeface(typeface, android.graphics.Typeface.BOLD); maxLines = 2 }
    val advertiser = TextView(c).apply { setTextColor(sub); setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f); maxLines = 1 }
    titles.addView(headline); titles.addView(advertiser)
    val badge = TextView(c).apply {
        this.text = if (arabic) "إعلان" else "Ad"
        setTextColor(Color.parseColor("#2B1A00")); setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2))
        background = GradientDrawable().apply { setColor(amber); cornerRadius = dp(c, 8).toFloat() }
    }
    header.addView(icon); header.addView(titles); header.addView(badge)

    val body = TextView(c).apply { setTextColor(sub); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f); maxLines = 3; setPadding(0, dp(c, 12), 0, 0) }
    val media = MediaView(c).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 170)).apply { topMargin = dp(c, 12) } }
    val cta = Button(c).apply {
        isAllCaps = false; setTextColor(onPrimary)
        background = GradientDrawable().apply { setColor(primary); cornerRadius = dp(c, 16).toFloat() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 48)).apply { topMargin = dp(c, 12) }
    }
    col.addView(header); col.addView(body); col.addView(media); col.addView(cta)
    root.addView(col)
    root.iconView = icon; root.headlineView = headline; root.advertiserView = advertiser
    root.bodyView = body; root.mediaView = media; root.callToActionView = cta
    return root
}

private fun bind(v: NativeAdView, ad: NativeAd) {
    (v.headlineView as TextView).text = ad.headline
    (v.advertiserView as TextView).apply { text = ad.advertiser ?: ""; visibility = if (ad.advertiser == null) View.GONE else View.VISIBLE }
    (v.bodyView as TextView).apply { text = ad.body ?: ""; visibility = if (ad.body == null) View.GONE else View.VISIBLE }
    (v.iconView as ImageView).apply {
        val d = ad.icon?.drawable
        if (d != null) { setImageDrawable(d); visibility = View.VISIBLE } else visibility = View.GONE
    }
    (v.callToActionView as Button).apply { text = ad.callToAction ?: ""; visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE }
    v.mediaView?.mediaContent = ad.mediaContent
    v.setNativeAd(ad)
}
