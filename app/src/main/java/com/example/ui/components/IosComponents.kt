package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MedColorKey
import com.example.model.Medication
import com.example.model.MedicationForm
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosRed
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun IosGroupedCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(18.dp)
  val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = shape,
      color = MaterialTheme.colorScheme.surface,
      border = border,
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  } else {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = shape,
      color = MaterialTheme.colorScheme.surface,
      border = border,
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  }
}

@Composable
fun AdherenceRing(
  progress: Float,
  centerPrimaryText: String,
  centerSecondaryText: String,
  modifier: Modifier = Modifier,
  size: Dp = 104.dp,
  strokeWidth: Dp = 11.dp,
  accentColor: Color = IosGreen,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
    label = "adherence_ring",
  )
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (animatedProgress > 0f) {
        drawArc(
          color = accentColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = centerPrimaryText,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = centerSecondaryText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

fun formIcon(form: MedicationForm): ImageVector =
  when (form) {
    MedicationForm.TABLET, MedicationForm.CAPSULE -> Icons.Rounded.Medication
    MedicationForm.LIQUID, MedicationForm.DROPS -> Icons.Rounded.WaterDrop
    MedicationForm.INHALER -> Icons.Rounded.LocalHospital
    MedicationForm.INJECTION -> Icons.Rounded.Vaccines
  }

@Composable
fun MedicationAvatar(
  colorKey: MedColorKey,
  form: MedicationForm,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(13.dp))
      .background(colorKey.color.copy(alpha = 0.14f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = formIcon(form),
      contentDescription = form.label,
      tint = colorKey.color,
      modifier = Modifier.size(size * 0.55f),
    )
  }
}

@Composable
fun LowStockBadge(
  medication: Medication,
  modifier: Modifier = Modifier,
) {
  val isEmpty = medication.isOutOfStock
  val badgeColor = if (isEmpty) IosRed else IosOrange
  val label = if (isEmpty) {
    "Out of stock"
  } else {
    "${medication.stockCount} left • ~${medication.estimatedDaysLeft}d"
  }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = badgeColor.copy(alpha = 0.14f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = badgeColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = badgeColor,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun LowStockAlertBanner(
  lowStockMedications: List<Medication>,
  onRefillClick: (Medication) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (lowStockMedications.isEmpty()) return
  val first = lowStockMedications.first()
  val hasOutOfStock = lowStockMedications.any { it.isOutOfStock }
  val accentColor = if (hasOutOfStock) IosRed else IosOrange

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = accentColor.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Inventory2,
          contentDescription = "Low supply warning",
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (lowStockMedications.size == 1) {
            "Order Refill: ${first.name}"
          } else {
            "${lowStockMedications.size} Medications Running Low"
          },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val subtitle = if (lowStockMedications.size == 1) {
          "${first.stockCount} ${first.parsedForm.unitLabel(first.stockCount)} remaining (~${first.estimatedDaysLeft} days left)"
        } else {
          lowStockMedications.take(2).joinToString(", ") { "${it.name} (${it.stockCount})" }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      FilledTonalButton(
        onClick = { onRefillClick(first) },
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = accentColor,
          contentColor = Color.White,
        ),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.testTag("banner_refill_button"),
      ) {
        Text(text = "Refill", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
fun NotificationPermissionBanner(
  onEnableClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IosGroupedCard(
    modifier = modifier,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = "Enable notifications",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Enable Dose & Refill Alerts",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Allow notifications so PillPilot can remind you at dose time and before you run out.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = onEnableClick,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.testTag("enable_notifications_button"),
      ) {
        Text("Allow", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
fun EmptyMedicationsCard(
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IosGroupedCard(
    modifier = modifier,
    contentPadding = PaddingValues(20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_meds_hero),
        contentDescription = "Medication tracker illustration",
        modifier = Modifier
          .fillMaxWidth()
          .height(150.dp)
          .clip(RoundedCornerShape(14.dp)),
        contentScale = ContentScale.Crop,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.empty_meds_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.empty_meds_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("empty_add_med_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.add_medication))
      }
    }
  }
}

@Composable
fun LightModeToggleButton(
  isLightMode: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onToggle,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .heightIn(min = 48.dp)
      .testTag("light_mode_toggle"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (isLightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
        contentDescription = if (isLightMode) "Light mode active, switch to dark mode" else "Dark mode active, switch to light mode",
        tint = if (isLightMode) IosOrange else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (isLightMode) "Light" else "Dark",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun PillPilotLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val accentColor = MaterialTheme.colorScheme.tertiary
  val containerBrush = Brush.linearGradient(
    colors = listOf(primaryColor, accentColor),
  )

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(11.dp))
      .background(containerBrush),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val w = this.size.width
      val h = this.size.height
      val pillWidth = w * 0.62f
      val pillHeight = h * 0.28f
      val pillLeft = (w - pillWidth) / 2f
      val pillTop = (h - pillHeight) / 2f

      rotate(degrees = -35f) {
        // Soft full capsule outline base
        drawRoundRect(
          color = Color.White.copy(alpha = 0.34f),
          topLeft = Offset(pillLeft, pillTop),
          size = Size(pillWidth, pillHeight),
          cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
        )
        // Bright left/top capsule half
        drawRoundRect(
          color = Color.White,
          topLeft = Offset(pillLeft, pillTop),
          size = Size(pillWidth * 0.56f, pillHeight),
          cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
        )
        // Crisp capsule seam
        drawLine(
          color = primaryColor.copy(alpha = 0.28f),
          start = Offset(w / 2f, pillTop + pillHeight * 0.14f),
          end = Offset(w / 2f, pillTop + pillHeight * 0.86f),
          strokeWidth = w * 0.035f,
          cap = StrokeCap.Round,
        )
      }

      // Subtle pilot spark dot at top-right
      drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = w * 0.055f,
        center = Offset(w * 0.78f, h * 0.22f),
      )
    }
  }
}

@Composable
fun PillPilotWordmark(
  modifier: Modifier = Modifier,
) {
  val accentBrush = Brush.linearGradient(
    colors = listOf(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.tertiary,
    ),
  )
  val brandTitle = buildAnnotatedString {
    withStyle(
      SpanStyle(
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.SemiBold,
      ),
    ) {
      append("Pill")
    }
    withStyle(
      SpanStyle(
        brush = accentBrush,
        fontWeight = FontWeight.ExtraBold,
      ),
    ) {
      append("Pilot")
    }
  }

  Row(
    modifier = modifier.testTag("pillpilot_wordmark"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PillPilotLogoMark(size = 36.dp)
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(
        text = brandTitle,
        fontFamily = PlusJakartaSansFamily,
        fontSize = 21.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.5).sp,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = IosGreen,
          modifier = Modifier.size(11.dp),
        )
        Text(
          text = "On-device • Private",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun PrivacyBadgeButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = IosGreen.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, IosGreen.copy(alpha = 0.35f)),
    modifier = modifier
      .size(48.dp)
      .testTag("privacy_info_button"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = "On-device privacy details",
        tint = IosGreen,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
fun PillPilotBrandHeader(
  isLightMode: Boolean,
  onToggleLightMode: () -> Unit,
  onPrivacyClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PillPilotWordmark(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPrivacyClick)
            .padding(end = 6.dp),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PrivacyBadgeButton(onClick = onPrivacyClick)
          LightModeToggleButton(
            isLightMode = isLightMode,
            onToggle = onToggleLightMode,
          )
        }
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
      )
    }
  }
}

@Composable
fun PrivacyInfoDialog(
  hasData: Boolean,
  isMutating: Boolean,
  onDismiss: () -> Unit,
  onClearAllData: () -> Unit,
) {
  var confirmErase by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(IosGreen.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = IosGreen,
          modifier = Modifier.size(26.dp),
        )
      }
    },
    title = {
      Text(
        text = stringResource(R.string.privacy_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrivacyGuaranteeRow(
          icon = Icons.Rounded.PhoneAndroid,
          title = "Stored Only on This Device",
          description = "All medications, schedules, and dose history live locally in your phone's private database.",
        )
        PrivacyGuaranteeRow(
          icon = Icons.Rounded.WifiOff,
          title = "Zero Internet or Server Pings",
          description = "PillPilot has no network permissions, no Google servers, and no accounts, analytics, or background pings. Nothing leaves your device.",
        )
        PrivacyGuaranteeRow(
          icon = Icons.Rounded.CloudOff,
          title = "No Cloud Backups",
          description = "Android cloud backup and device-to-device data extraction are disabled to protect your health records.",
        )

        if (hasData) {
          if (!confirmErase) {
            OutlinedButton(
              onClick = { confirmErase = true },
              enabled = !isMutating,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = IosRed),
              border = BorderStroke(1.dp, IosRed.copy(alpha = 0.45f)),
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .testTag("erase_all_data_button"),
            ) {
              Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Erase All Local Data")
            }
          } else {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = IosRed.copy(alpha = 0.1f),
              border = BorderStroke(1.dp, IosRed.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Permanently delete all medications, reminders, and logs from this device?",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Medium,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = { confirmErase = false },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Cancel")
                  }
                  Button(
                    onClick = onClearAllData,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = IosRed,
                      contentColor = Color.White,
                    ),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("confirm_erase_all_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Erase")
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun PrivacyGuaranteeRow(
  icon: ImageVector,
  title: String,
  description: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}


