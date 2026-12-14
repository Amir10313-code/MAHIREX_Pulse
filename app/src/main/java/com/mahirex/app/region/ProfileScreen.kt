package com.mahirex.app.region

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahirex.app.MainActivity
import com.mahirex.app.R
import com.mahirex.app.Screen
import com.mahirex.app.glass.GlassBackground
import com.mahirex.app.glass.GlassButton
import com.mahirex.app.glass.GlassCard
import com.mahirex.app.glass.GlassTheme
import com.mahirex.app.glass.LocalBlurLevel
import com.mahirex.app.glass.LocalGlass
import com.mahirex.app.glass.glassSource
import com.mahirex.app.glass.rememberGlassBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** "Phone profile & region" page. A Compose screen hosted in the existing View navigation through ComposeView. */
class ProfileScreen(private val act: MainActivity) : Screen() {
    private val resumeTick = mutableStateOf(0)

    override fun build(): View {
        val v = ComposeView(act)
        v.setContent { GlassTheme { ProfileContent(resumeTick) } }
        return v
    }

    // refresh when the user comes back (e.g. after changing a system setting): an event, not polling
    override fun onResume() {
        resumeTick.value = resumeTick.value + 1
    }
}

@Composable
private fun ProfileContent(resumeTick: State<Int>) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val cfg = LocalConfiguration.current
    val level = LocalBlurLevel.current
    val backdrop = rememberGlassBackdrop()

    var region by remember { mutableStateOf<SoftwareRegion?>(null) }
    var sections by remember { mutableStateOf<List<ProfileSection>>(emptyList()) }

    // the software region does not change while the app runs: read it once, off the main thread
    LaunchedEffect(Unit) {
        region = withContext(Dispatchers.IO) {
            try {
                RegionReader.read()
            } catch (e: Throwable) {
                SoftwareRegion(RegionReader.family(), emptyList())
            }
        }
    }
    // live: rebuild only when the system reports a change
    LaunchedEffect(region) {
        ProfileEvents.changes(ctx).collect { sections = ProfileBuilder.build(ctx, view, region) }
    }
    LaunchedEffect(resumeTick.value, region, cfg) { sections = ProfileBuilder.build(ctx, view, region) }

    val summary = remember(region, sections) { ProfileBuilder.summary(ctx, region) }
    val text = remember(sections, summary) { ProfileBuilder.toText(sections) }

    Box(Modifier.fillMaxSize()) {
        GlassBackground(Modifier.glassSource(backdrop, level))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(340.dp), // 1 column on phones, more on tablets / foldables
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary", span = { GridItemSpan(maxLineSpan) }) {
                // the only card with real blur: fewer simultaneous blur layers
                GlassCard(backdrop = backdrop) {
                    val t = LocalGlass.current
                    Text(stringResource(R.string.pf_title), color = t.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    for (r in summary) RowItem(r.label, r.value)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.pf_live_note), color = t.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(stringResource(R.string.pf_copy), { copyText(ctx, text) }, Modifier.weight(1f))
                        GlassButton(stringResource(R.string.pf_share), { shareText(ctx, text) }, Modifier.weight(1f), prominent = false)
                    }
                }
            }
            items(sections, key = { it.id }) { s -> SectionCard(s) }
        }
    }
}

@Composable
private fun SectionCard(s: ProfileSection) {
    val t = LocalGlass.current
    GlassCard {
        Text(s.title, color = t.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        for (r in s.rows) RowItem(r.label, r.value)
    }
}

@Composable
private fun RowItem(label: String, value: String) {
    val t = LocalGlass.current
    if (label.isEmpty()) {
        Text(value, color = t.textMuted, fontSize = 12.sp, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 6.dp))
        return
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, color = t.textMuted, fontSize = 12.5.sp, modifier = Modifier.weight(0.42f))
        Text(value, color = t.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(0.58f))
    }
}

private fun copyText(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("MAHIREX", text))
    // Android 13+ shows its own "copied" confirmation
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, R.string.pf_copied, Toast.LENGTH_SHORT).show()
}

private fun shareText(ctx: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    ctx.startActivity(Intent.createChooser(i, ctx.getString(R.string.pf_share)))
}
