package com.vectortech.termux.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vectortech.termux.R
import com.vectortech.termux.ui.components.VectorListItem
import com.vectortech.termux.ui.components.VectorNeonButton
import com.vectortech.termux.ui.components.VectorPanel
import com.vectortech.termux.ui.components.VectorTag
import com.vectortech.termux.ui.theme.VectorColors

/** About — VECTOR TECH / CHAD FDEV branding + socials. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val openUrl: (String) -> Unit = { u ->
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
    }

    VectorScreen(title = "About", subtitle = "VECTOR TERMUX 1.0.0") {
        VectorPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_vector_logo),
                    contentDescription = "VECTOR logo",
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("VECTOR TERMUX", style = MaterialTheme.typography.headlineMedium,
                        color = VectorColors.NeonCyan, fontWeight = FontWeight.Bold)
                    Text("Android terminal · by CHAD FDEV", style = MaterialTheme.typography.bodyMedium,
                        color = VectorColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VectorTag("v1.0.0")
                        VectorTag("Spain", VectorColors.NeonViolet)
                        VectorTag("ethical", VectorColors.NeonLime)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        VectorPanel {
            Text("VECTOR TECH", style = MaterialTheme.typography.titleLarge, color = VectorColors.NeonViolet,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Software · websites · apps · AI. \"vic_hack_tech upgrading, always be ethical.\"",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        Text("Connect", style = MaterialTheme.typography.titleMedium, color = VectorColors.NeonCyan)
        Spacer(Modifier.height(6.dp))
        VectorListItem(icon = { Icon(Icons.Outlined.Code, null, tint = VectorColors.NeonCyan) },
            title = "GitHub", subtitle = "github.com/vic-tech7",
            onClick = { openUrl("https://github.com/vic-tech7") })
        VectorListItem(icon = { Icon(Icons.Outlined.Public, null, tint = VectorColors.NeonCyan) },
            title = "Website", subtitle = "vector-tech.netlify.app",
            onClick = { openUrl("https://vector-tech.netlify.app") })
        VectorListItem(icon = { Icon(Icons.Outlined.Email, null, tint = VectorColors.NeonViolet) },
            title = "Email", subtitle = "vectordevtech@gmail.com",
            onClick = { openUrl("mailto:vectordevtech@gmail.com") })
        VectorListItem(icon = { Icon(Icons.Outlined.Forum, null, tint = VectorColors.NeonLime) },
            title = "WhatsApp Channel", subtitle = "VECTOR TECH channel",
            onClick = { openUrl("https://whatsapp.com/channel/0029VbCrIl484Om8f9fCr73A") })
        VectorListItem(icon = { Icon(Icons.Outlined.PhotoCamera, null, tint = VectorColors.NeonMagenta) },
            title = "Instagram", subtitle = "official_vectortech",
            onClick = { openUrl("https://instagram.com/official_vectortech") })
        VectorListItem(icon = { Icon(Icons.Outlined.MusicNote, null, tint = VectorColors.NeonCyan) },
            title = "TikTok", subtitle = "@official_vectortech",
            onClick = { openUrl("https://tiktok.com/@official_vectortech") })
        VectorListItem(icon = { Icon(Icons.Outlined.Work, null, tint = VectorColors.NeonViolet) },
            title = "LinkedIn", subtitle = "victor-dibie-dev-tech",
            onClick = { openUrl("https://www.linkedin.com/in/victor-dibie-dev-tech") })
        Spacer(Modifier.height(16.dp))
        VectorPanel {
            Text("VECTOR TERMUX is an original terminal created and branded by CHAD FDEV / VECTOR TECH (Spain). " +
                "All design, UI and branding are the author's own work. The native runtime is wired separately before shipping.",
                style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VectorNeonButton("Back", onClick = onBack, accent = VectorColors.TextSecondary)
        }
    }
}
