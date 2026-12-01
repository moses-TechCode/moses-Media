package com.example.feature.player

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.PlayerBackgroundType
import com.example.media.artwork.MediaArtworkLoader
import com.example.ui.theme.LocalLiquidGlassStyle
import com.example.ui.theme.MosesAdaptiveSurface
import kotlinx.coroutines.launch

data class SolidBackgroundPreset(
  val id: String,
  val label: String,
  val color: Color,
)

data class GradientBackgroundPreset(
  val id: String,
  val label: String,
  val colors: List<Color>,
)

data class ImageBackgroundPreset(
  val id: String,
  val label: String,
  val drawableRes: Int,
)

object PlayerBackgroundPresets {
  val solidColors =
    listOf(
      SolidBackgroundPreset("slate", "Midnight Slate", Color(0xFF0E1629)),
      SolidBackgroundPreset("indigo", "Deep Indigo", Color(0xFF1A1442)),
      SolidBackgroundPreset("emerald", "Pine Night", Color(0xFF0B2524)),
      SolidBackgroundPreset("burgundy", "Velvet Plum", Color(0xFF2B1124)),
      SolidBackgroundPreset("obsidian", "Obsidian", Color(0xFF121218)),
      SolidBackgroundPreset("ocean", "Abyss Blue", Color(0xFF0A1E36)),
    )

  val gradients =
    listOf(
      GradientBackgroundPreset(
        id = "cosmic",
        label = "Cosmic Violet",
        colors = listOf(Color(0xFF281654), Color(0xFF111834), Color(0xFF0A0F1F)),
      ),
      GradientBackgroundPreset(
        id = "aurora",
        label = "Aurora Mint",
        colors = listOf(Color(0xFF0F3D3E), Color(0xFF13223A), Color(0xFF090E1B)),
      ),
      GradientBackgroundPreset(
        id = "sunset",
        label = "Sunset Dusk",
        colors = listOf(Color(0xFF4A183D), Color(0xFF24163A), Color(0xFF0B1020)),
      ),
      GradientBackgroundPreset(
        id = "oceanic",
        label = "Ocean Tide",
        colors = listOf(Color(0xFF0B3A5E), Color(0xFF0F1E3A), Color(0xFF080D1A)),
      ),
      GradientBackgroundPreset(
        id = "ember",
        label = "Warm Ember",
        colors = listOf(Color(0xFF3F2316), Color(0xFF1F1526), Color(0xFF0C0E18)),
      ),
    )

  val presetImages =
    listOf(
      ImageBackgroundPreset("aurora", "Aurora Sky", R.drawable.img_bg_aurora),
      ImageBackgroundPreset("nebula", "Nebula Haze", R.drawable.img_bg_nebula),
      ImageBackgroundPreset("ocean", "Deep Wave", R.drawable.img_bg_ocean),
    )

  fun describe(config: PlayerBackgroundConfig): String =
    when (config.type) {
      PlayerBackgroundType.DEFAULT -> "Default"
      PlayerBackgroundType.SOLID_COLOR ->
        solidColors.firstOrNull { it.id == config.presetId }?.label ?: "Solid Color"
      PlayerBackgroundType.GRADIENT ->
        gradients.firstOrNull { it.id == config.presetId }?.label ?: "Gradient"
      PlayerBackgroundType.PRESET_IMAGE ->
        presetImages.firstOrNull { it.id == config.presetId }?.label ?: "Preset Art"
      PlayerBackgroundType.GALLERY_IMAGE -> "Gallery Photo"
      PlayerBackgroundType.MEDIA_ARTWORK -> "Current Artwork"
    }
}

@Composable
fun PlayerBackgroundLayer(
  config: PlayerBackgroundConfig,
  artworkUri: String?,
  modifier: Modifier = Modifier,
) {
  val isPhotoOrArt =
    config.type == PlayerBackgroundType.PRESET_IMAGE ||
      config.type == PlayerBackgroundType.GALLERY_IMAGE ||
      config.type == PlayerBackgroundType.MEDIA_ARTWORK

  Box(modifier = modifier.fillMaxSize()) {
    when (config.type) {
      PlayerBackgroundType.DEFAULT -> {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.surface,
                  )
                )
              )
        )
      }
      PlayerBackgroundType.SOLID_COLOR -> {
        val solid =
          PlayerBackgroundPresets.solidColors.firstOrNull { it.id == config.presetId }
            ?: PlayerBackgroundPresets.solidColors.first()
        Box(modifier = Modifier.fillMaxSize().background(solid.color))
      }
      PlayerBackgroundType.GRADIENT -> {
        val gradient =
          PlayerBackgroundPresets.gradients.firstOrNull { it.id == config.presetId }
            ?: PlayerBackgroundPresets.gradients.first()
        Box(
          modifier =
            Modifier.fillMaxSize().background(Brush.verticalGradient(colors = gradient.colors))
        )
      }
      PlayerBackgroundType.PRESET_IMAGE -> {
        val preset =
          PlayerBackgroundPresets.presetImages.firstOrNull { it.id == config.presetId }
            ?: PlayerBackgroundPresets.presetImages.first()
        Image(
          painter = painterResource(id = preset.drawableRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      PlayerBackgroundType.GALLERY_IMAGE -> {
        val uri = config.galleryUri
        if (!uri.isNullOrBlank()) {
          AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.img_bg_nebula),
            error = painterResource(id = R.drawable.img_bg_nebula),
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_bg_nebula),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
      PlayerBackgroundType.MEDIA_ARTWORK -> {
        val blurModifier =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(22.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
          } else {
            Modifier
          }
        if (!artworkUri.isNullOrBlank()) {
          AsyncImage(
            model = artworkUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.img_album_placeholder),
            error = painterResource(id = R.drawable.img_album_placeholder),
            modifier = Modifier.fillMaxSize().then(blurModifier),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_album_placeholder),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().then(blurModifier),
          )
        }
      }
    }

    if (isPhotoOrArt) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color.Black.copy(alpha = 0.42f),
                  Color.Black.copy(alpha = 0.56f),
                  Color.Black.copy(alpha = 0.72f),
                )
              )
            )
      )
    }
  }
}

fun PlayerBackgroundConfig.usesDarkForeground(): Boolean = type != PlayerBackgroundType.DEFAULT

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerBackgroundSheet(
  currentConfig: PlayerBackgroundConfig,
  currentArtworkUri: String?,
  sampleTitle: String,
  sampleArtist: String,
  onApply: (PlayerBackgroundConfig) -> Unit,
  onRestoreDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val glass = LocalLiquidGlassStyle.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var stagedConfig by remember(currentConfig) { mutableStateOf(currentConfig) }
  var selectedCategory by remember(currentConfig) { mutableStateOf(currentConfig.type) }

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        coroutineScope.launch {
          val savedUri = MediaArtworkLoader.saveGalleryBackgroundLocally(context, uri)
          if (!savedUri.isNullOrBlank()) {
            val next =
              PlayerBackgroundConfig(
                type = PlayerBackgroundType.GALLERY_IMAGE,
                presetId = "gallery",
                galleryUri = savedUri,
              )
            stagedConfig = next
            selectedCategory = PlayerBackgroundType.GALLERY_IMAGE
          }
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor =
      if (glass.enabled) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
      else MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .testTag("player_background_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = stringResource(R.string.player_bg_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Active preview: ${PlayerBackgroundPresets.describe(stagedConfig)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Live Preview Card before applying
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(22.dp))
            .testTag("bg_live_preview"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          PlayerBackgroundLayer(
            config = stagedConfig,
            artworkUri = currentArtworkUri,
            modifier = Modifier.fillMaxSize(),
          )
          val previewForeground =
            if (stagedConfig.usesDarkForeground()) Color.White
            else MaterialTheme.colorScheme.onBackground
          Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier =
                Modifier.size(72.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              if (!currentArtworkUri.isNullOrBlank()) {
                AsyncImage(
                  model = currentArtworkUri,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.35f),
              ) {
                Text(
                  text = stringResource(R.string.player_bg_preview),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = sampleTitle.ifBlank { "Now Playing Preview" },
                style = MaterialTheme.typography.titleMedium,
                color = previewForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = sampleArtist.ifBlank { "Moses Media" },
                style = MaterialTheme.typography.bodySmall,
                color = previewForeground.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
              }
            }
          }
        }
      }

      // Category Selector
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PlayerBackgroundType.entries.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = {
              selectedCategory = category
              when (category) {
                PlayerBackgroundType.DEFAULT -> stagedConfig = PlayerBackgroundConfig()
                PlayerBackgroundType.MEDIA_ARTWORK ->
                  stagedConfig =
                    PlayerBackgroundConfig(
                      type = PlayerBackgroundType.MEDIA_ARTWORK,
                      presetId = "media_artwork",
                    )
                PlayerBackgroundType.SOLID_COLOR ->
                  if (stagedConfig.type != PlayerBackgroundType.SOLID_COLOR) {
                    stagedConfig =
                      PlayerBackgroundConfig(
                        type = PlayerBackgroundType.SOLID_COLOR,
                        presetId = PlayerBackgroundPresets.solidColors.first().id,
                      )
                  }
                PlayerBackgroundType.GRADIENT ->
                  if (stagedConfig.type != PlayerBackgroundType.GRADIENT) {
                    stagedConfig =
                      PlayerBackgroundConfig(
                        type = PlayerBackgroundType.GRADIENT,
                        presetId = PlayerBackgroundPresets.gradients.first().id,
                      )
                  }
                PlayerBackgroundType.PRESET_IMAGE ->
                  if (stagedConfig.type != PlayerBackgroundType.PRESET_IMAGE) {
                    stagedConfig =
                      PlayerBackgroundConfig(
                        type = PlayerBackgroundType.PRESET_IMAGE,
                        presetId = PlayerBackgroundPresets.presetImages.first().id,
                      )
                  }
                PlayerBackgroundType.GALLERY_IMAGE -> {
                  if (!stagedConfig.galleryUri.isNullOrBlank()) {
                    stagedConfig =
                      stagedConfig.copy(
                        type = PlayerBackgroundType.GALLERY_IMAGE,
                        presetId = "gallery",
                      )
                  }
                }
              }
            },
            modifier = Modifier.testTag("bg_tab_${category.name.lowercase()}"),
            label = { Text(text = category.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
          )
        }
      }

      // Category-specific controls
      when (selectedCategory) {
        PlayerBackgroundType.DEFAULT -> {
          MosesAdaptiveSurface(shape = RoundedCornerShape(16.dp)) {
            Text(
              text = "Uses your adaptive theme palette as the Now Playing backdrop.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
        PlayerBackgroundType.SOLID_COLOR -> {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
          ) {
            items(PlayerBackgroundPresets.solidColors, key = { it.id }) { preset ->
              val isSelected =
                stagedConfig.type == PlayerBackgroundType.SOLID_COLOR &&
                  stagedConfig.presetId == preset.id
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                  Modifier.clickable {
                    stagedConfig =
                      PlayerBackgroundConfig(
                        type = PlayerBackgroundType.SOLID_COLOR,
                        presetId = preset.id,
                      )
                  }.testTag("bg_solid_${preset.id}"),
              ) {
                Surface(
                  modifier = Modifier.size(56.dp),
                  shape = CircleShape,
                  color = preset.color,
                  border =
                    BorderStroke(
                      width = if (isSelected) 3.dp else 1.dp,
                      color =
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else Color.White.copy(alpha = 0.25f),
                    ),
                ) {
                  if (isSelected) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = preset.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        PlayerBackgroundType.GRADIENT -> {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
          ) {
            items(PlayerBackgroundPresets.gradients, key = { it.id }) { preset ->
              val isSelected =
                stagedConfig.type == PlayerBackgroundType.GRADIENT &&
                  stagedConfig.presetId == preset.id
              Surface(
                onClick = {
                  stagedConfig =
                    PlayerBackgroundConfig(
                      type = PlayerBackgroundType.GRADIENT,
                      presetId = preset.id,
                    )
                },
                modifier = Modifier.width(104.dp).height(88.dp).testTag("bg_gradient_${preset.id}"),
                shape = RoundedCornerShape(16.dp),
                border =
                  BorderStroke(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                  ),
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxSize().background(Brush.verticalGradient(preset.colors))
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp),
                    )
                  }
                  Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                  )
                }
              }
            }
          }
        }
        PlayerBackgroundType.PRESET_IMAGE -> {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
          ) {
            items(PlayerBackgroundPresets.presetImages, key = { it.id }) { preset ->
              val isSelected =
                stagedConfig.type == PlayerBackgroundType.PRESET_IMAGE &&
                  stagedConfig.presetId == preset.id
              Surface(
                onClick = {
                  stagedConfig =
                    PlayerBackgroundConfig(
                      type = PlayerBackgroundType.PRESET_IMAGE,
                      presetId = preset.id,
                    )
                },
                modifier = Modifier.width(120.dp).height(90.dp).testTag("bg_image_${preset.id}"),
                shape = RoundedCornerShape(16.dp),
                border =
                  BorderStroke(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                  ),
              ) {
                Box(modifier = Modifier.fillMaxSize()) {
                  Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = preset.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  Box(
                    modifier =
                      Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f))
                  )
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp),
                    )
                  }
                  Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                  )
                }
              }
            }
          }
        }
        PlayerBackgroundType.GALLERY_IMAGE -> {
          Button(
            onClick = {
              galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("bg_pick_gallery_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(imageVector = Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.player_bg_pick_gallery))
          }
        }
        PlayerBackgroundType.MEDIA_ARTWORK -> {
          OutlinedButton(
            onClick = {
              stagedConfig =
                PlayerBackgroundConfig(
                  type = PlayerBackgroundType.MEDIA_ARTWORK,
                  presetId = "media_artwork",
                )
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("bg_use_artwork_btn"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            Icon(imageVector = Icons.Rounded.Image, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.player_bg_use_artwork))
          }
        }
      }

      // Action buttons: Restore Default & Apply
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = {
            stagedConfig = PlayerBackgroundConfig()
            selectedCategory = PlayerBackgroundType.DEFAULT
            onRestoreDefault()
          },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("bg_restore_default_btn"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Restore,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_restore_default))
        }
        Button(
          onClick = { onApply(stagedConfig) },
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bg_apply_btn"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_apply))
        }
      }
    }
  }
}
