package com.sameerasw.island.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.ui.core.sheets.LicensesBottomSheet
import com.sameerasw.island.utils.HapticUtil

private const val WEBSITE_URL = "https://sameerasw.com"
private const val TELEGRAM_URL = "https://t.me/tidwib"
private const val EMAIL = "mail@sameerasw.com"
private const val REPO = "sameerasw/island"

private val AVATAR_SIZE = 180.dp
private val START_SHAPE = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
private val MIDDLE_SHAPE = RoundedCornerShape(6.dp)
private val END_SHAPE = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutCard(onAvatarLongClick: (Offset) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    var showLicenses by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "${stringResource(R.string.app_name)} v${IslandHost.current.versionName}",
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.app_description),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )

        val rotation by rememberInfiniteTransition(label = "avatar").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 30_000, easing = LinearEasing), RepeatMode.Restart),
            label = "avatar_rotation",
        )
        var avatarCenter by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = Modifier
                .size(AVATAR_SIZE)
                .onGloballyPositioned { avatarCenter = it.boundsInRoot().center }
                .graphicsLayer { rotationZ = rotation }
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onAvatarLongClick(avatarCenter) },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.avatar),
                contentDescription = stringResource(R.string.content_desc_developer_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(AVATAR_SIZE)
                    .graphicsLayer { rotationZ = -rotation },
            )
        }

        Text(
            text = stringResource(R.string.developed_by_format, stringResource(R.string.app_developer_name)),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            LinkButton(R.drawable.rounded_globe_24, stringResource(R.string.action_website), START_SHAPE) { openUrl(context, WEBSITE_URL) }
            LinkButton(R.drawable.rounded_mail_24, stringResource(R.string.action_contact), MIDDLE_SHAPE) { sendEmail(context) }
            LinkButton(R.drawable.brand_telegram, stringResource(R.string.action_telegram), END_SHAPE) { openUrl(context, TELEGRAM_URL) }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable {
                    HapticUtil.performUIHaptic(view)
                    openUrl(context, "https://github.com/$REPO")
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(painterResource(R.drawable.brand_github), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = REPO, style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = {
                HapticUtil.performUIHaptic(view)
                showLicenses = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(painterResource(R.drawable.rounded_code_24), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_licenses_and_credits))
        }
    }

    if (showLicenses) LicensesBottomSheet(onDismissRequest = { showLicenses = false })
}

@Composable
private fun LinkButton(@DrawableRes iconRes: Int, label: String, shape: Shape, onClick: () -> Unit) {
    val view = LocalView.current
    Button(
        onClick = {
            HapticUtil.performUIHaptic(view)
            onClick()
        },
        shape = shape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(painterResource(iconRes), contentDescription = label, modifier = Modifier.size(24.dp))
    }
}

fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
}

private fun sendEmail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$EMAIL".toUri()).putExtra(Intent.EXTRA_SUBJECT, "Hello from Island")
    try {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.send_email_chooser_title)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.error_no_email_app, Toast.LENGTH_SHORT).show()
    }
}
