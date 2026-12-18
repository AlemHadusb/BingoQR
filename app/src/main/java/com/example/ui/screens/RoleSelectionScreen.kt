package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppRole
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.GoldSecondary

@Composable
fun RoleSelectionScreen(
  onSelectRole: (AppRole) -> Unit,
) {
  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.background,
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  MaterialTheme.colorScheme.background,
                )
            )
          ),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 820.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Brand Hero Banner
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = EmeraldPrimary,
          tonalElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = R.drawable.bingo_guard_icon_1797571207066),
              contentDescription = "Bingo Guard QR logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Bingo Guard QR",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "የቢንጎ ካርቴላ መቆጣጠሪያ • 1–20,000",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WifiTethering,
                    contentDescription = null,
                    tint = Color(0xFFA7F3D0),
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Offline Wi-Fi Hotspot • ኢንተርኔት አያስፈልግም",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
          text = "Select Device Role • የመሳሪያ ሚና ይምረጡ",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            "Use 1 Admin phone as the central Wi-Fi Hotspot server, and 3–5 Registrar phones to scan cartelas simultaneously.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(18.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isWide = maxWidth >= 600.dp
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              RoleOptionCard(
                title = "Admin (አድሚን)",
                subtitle = "Host Hotspot Server & Guard Cards",
                bullets =
                  listOf(
                    "Starts local server & Connection QR",
                    "Enforces strict atomic anti-duplicate DB",
                    "Live 20,000 card stats, search & CSV/JSON export",
                  ),
                icon = Icons.Rounded.AdminPanelSettings,
                accentColor = EmeraldPrimary,
                containerTint = EmeraldContainer,
                onContainerTint = EmeraldOnContainer,
                testTag = "role_admin_button",
                onClick = { onSelectRole(AppRole.ADMIN) },
                modifier = Modifier.weight(1f),
              )
              RoleOptionCard(
                title = "Registrar (መዝጋቢ)",
                subtitle = "Scan Player Cartela QR Codes",
                bullets =
                  listOf(
                    "Connect via Admin QR or local IP",
                    "Continuous QR scanner + Torch + Manual entry",
                    "Instant green confirm or red duplicate alarm",
                  ),
                icon = Icons.Rounded.QrCodeScanner,
                accentColor = GoldSecondary,
                containerTint = GoldContainer,
                onContainerTint = GoldOnContainer,
                testTag = "role_registrar_button",
                onClick = { onSelectRole(AppRole.REGISTRAR) },
                modifier = Modifier.weight(1f),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              RoleOptionCard(
                title = "Admin (አድሚን)",
                subtitle = "Host Hotspot Server & Guard Cards",
                bullets =
                  listOf(
                    "Starts local server & Connection QR",
                    "Enforces strict atomic anti-duplicate DB",
                    "Live 20,000 card stats, search & CSV/JSON export",
                  ),
                icon = Icons.Rounded.AdminPanelSettings,
                accentColor = EmeraldPrimary,
                containerTint = EmeraldContainer,
                onContainerTint = EmeraldOnContainer,
                testTag = "role_admin_button",
                onClick = { onSelectRole(AppRole.ADMIN) },
                modifier = Modifier.fillMaxWidth(),
              )
              RoleOptionCard(
                title = "Registrar (መዝጋቢ)",
                subtitle = "Scan Player Cartela QR Codes",
                bullets =
                  listOf(
                    "Connect via Admin QR or local IP",
                    "Continuous QR scanner + Torch + Manual entry",
                    "Instant green confirm or red duplicate alarm",
                  ),
                icon = Icons.Rounded.QrCodeScanner,
                accentColor = GoldSecondary,
                containerTint = GoldContainer,
                onContainerTint = GoldOnContainer,
                testTag = "role_registrar_button",
                onClick = { onSelectRole(AppRole.REGISTRAR) },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Hall Setup Guide
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Hall Setup Checklist • የአጠቃቀም መመሪያ",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SetupStepRow(1, "Turn on Personal Wi-Fi Hotspot on the Admin phone (no mobile data needed).")
            Spacer(modifier = Modifier.height(6.dp))
            SetupStepRow(2, "Connect all Registrar phones to the Admin's Wi-Fi Hotspot.")
            Spacer(modifier = Modifier.height(6.dp))
            SetupStepRow(3, "Scan the Admin Connection QR from each Registrar phone and start scanning!")
          }
        }
      }
    }
  }
}

@Composable
private fun RoleOptionCard(
  title: String,
  subtitle: String,
  bullets: List<String>,
  icon: ImageVector,
  accentColor: Color,
  containerTint: Color,
  onContainerTint: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.testTag(testTag),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(containerTint),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = onContainerTint,
            modifier = Modifier.size(28.dp),
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = accentColor,
            fontWeight = FontWeight.Medium,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = accentColor,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      bullets.forEach { line ->
        Row(
          modifier = Modifier.padding(vertical = 3.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier =
              Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = line,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SetupStepRow(step: Int, text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Surface(
      shape = CircleShape,
      color = EmeraldContainer,
      modifier = Modifier.size(22.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = step.toString(),
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldOnContainer,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
