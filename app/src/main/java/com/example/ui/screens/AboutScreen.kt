package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BuddyMood
import com.example.ui.components.CrystalButton
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.LeafCardShape
import com.example.ui.components.OriginalParaLogo
import com.example.ui.components.ParaBuddyMascot
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple

private const val DEVELOPER_PAGE_URI = "https://www.facebook.com/share/1FQitKE6Hb/"

fun openDeveloperPage(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_PAGE_URI)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "লিংকটি খোলার জন্য কোনো অ্যাপ পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AboutScreen(
    animateMascot: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = ParaTheme.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে", tint = colors.textPrimary)
            }
            Text("About Software", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        GlassCard(
            strong = true,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OriginalParaLogo(size = 138.dp)
                Text(
                    text = "PARA (প্যারা)",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.brand_slogan),
                    style = MaterialTheme.typography.titleMedium,
                    color = CrystalAqua,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.brand_secondary_slogan),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassBadge(stringResource(R.string.app_version), LimeGreen, icon = Icons.Rounded.Verified)
                    GlassBadge("Offline First", SoftPurple)
                }
            }
        }

        GlassCard(
            shape = LeafCardShape(flip = false),
            strong = true,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("সফটওয়্যার তথ্য", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                InfoRow("Product Name", "PARA (প্যারা)")
                InfoRow("Category", stringResource(R.string.app_category))
                InfoRow("Currency", stringResource(R.string.currency_name))
                InfoRow("Calculation Engine", "Deterministic Integer Poisha (BigDecimal)")
                InfoRow("Storage", "100% On-Device Private (Room Database)")
            }
        }

        GlassCard(
            shape = LeafCardShape(flip = true),
            strong = true,
            borderColor = CrystalAqua.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp),
            onClick = { openDeveloperPage(context) }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ParaBuddyMascot(mood = BuddyMood.COOL, size = 84.dp, animate = animateMascot)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        GlassBadge("Developer Studio", CrystalAqua, icon = Icons.Rounded.Code)
                        Text(
                            text = stringResource(R.string.developer_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.developer_credit),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                CrystalButton(
                    onClick = { openDeveloperPage(context) },
                    gradientColors = listOf(Color(0xFF0096C7), CrystalCyan),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    testTag = "developer_page_button"
                ) {
                    Text(
                        text = stringResource(R.string.developer_name),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = ParaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.End
        )
    }
}
