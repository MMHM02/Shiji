package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.tr

import android.net.Uri
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val avatarOptions = listOf(
    "👤", "😊", "💪", "🏃", "🥗", "🍎", "🔥", "⚡", "🌟", "💚",
    "🦸", "🧘", "🏋️", "🤸", "🎯", "🍳", "🥑", "🐼", "🦊", "🐱"
)

@Composable
fun EditProfileDialog(
    currentName: String,
    currentAvatar: String,
    onSave: (name: String, avatar: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    var selectedAvatar by rememberSaveable { mutableStateOf(currentAvatar) }
    var imageToCrop by remember { mutableStateOf<Bitmap?>(null) }
    var croppedAvatar by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picked: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            loading = true
            error = null
            scope.launch {
                try {
                    imageToCrop = loadAvatarImage(context, uri)
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    error = tr("无法读取这张图片，请换一张或从文件选择。", "無法讀取這張圖片，請換一張或從檔案選擇。", "Could not load this image. Choose another or pick from files.", "この画像を読み込めません。別の画像を選ぶかファイルから選択してください。", "No se pudo leer la imagen. Elige otra o selecciona desde archivos.", "Impossible de lire cette image. Choisissez-en une autre ou parcourez vos fichiers.")
                } finally {
                    loading = false
                }
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), picked)
    val documents = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), picked)
    fun chooseFile() {
        try {
            documents.launch(arrayOf("image/*"))
        } catch (_: ActivityNotFoundException) {
            error = tr("系统没有可用的图片选择器，可以使用 Emoji 头像。", "系統沒有可用的圖片選擇器，可使用 Emoji 頭像。", "No image picker found on this device. You can use an Emoji avatar instead.", "利用可能な画像ピッカーが見つかりません。絵文字アバターを使用できます。", "No hay selector de imágenes disponible. Puedes usar un avatar emoji.", "Aucun sélecteur d'images disponible. Vous pouvez utiliser un avatar emoji.")
        }
    }

    imageToCrop?.let { bitmap ->
        AvatarCropDialog(
            bitmap = bitmap,
            onCrop = { croppedAvatar = it; imageToCrop = null },
            onDismiss = { imageToCrop = null }
        )
        return
    }

    val busy = loading || saving
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(t("编辑资料", "編輯資料", "Edit Profile", "プロフィールを編集", "Editar perfil", "Modifier le profil"), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Avatar preview
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val preview = croppedAvatar
                        if (preview == null) AvatarContent(selectedAvatar)
                        else Image(remember(preview) { preview.asImageBitmap() }, t("裁剪后的头像", "裁切後的頭像", "Cropped avatar", "トリミング後のアバター", "Avatar recortado", "Avatar recadré"), Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    TextButton(enabled = !busy, onClick = feedbackClick {
                        try {
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } catch (_: ActivityNotFoundException) { chooseFile() }
                    }) { Text(t("从相册选择", "從相簿選擇", "Gallery", "アルバム", "Galería", "Galerie")) }
                    TextButton(enabled = !busy, onClick = feedbackClick { chooseFile() }) { Text(t("从文件选择", "從檔案選擇", "Files", "ファイル", "Archivos", "Fichiers")) }
                }
                if (loading) Text(t("正在读取图片…", "正在讀取圖片…", "Loading image…", "画像を読み込み中…", "Cargando imagen…", "Chargement…"), style = MaterialTheme.typography.bodySmall)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                Spacer(Modifier.height(12.dp))

                // Name
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(t("昵称", "暱稱", "Nickname", "ニックネーム", "Apodo", "Pseudo")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))

                // Emoji avatar picker
                Text(t("或选择 Emoji 头像", "或選擇 Emoji 頭像", "Or pick an Emoji avatar", "または絵文字アバターを選択", "O elige un avatar emoji", "Ou choisissez un avatar emoji"), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(avatarOptions) { avatar ->
                        val isSelected = croppedAvatar == null && avatar == selectedAvatar
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape)
                                )
                                .feedbackClickable(enabled = !busy) {
                                    selectedAvatar = avatar
                                    croppedAvatar = null
                                    error = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(avatar, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = !busy, onClick = feedbackClick {
                saving = true
                scope.launch {
                    try {
                        val avatar = croppedAvatar?.let { saveAvatar(context, it).absolutePath } ?: selectedAvatar
                        onSave(name.ifBlank { currentName }, avatar)
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        error = tr("头像保存失败，请重试。", "頭像儲存失敗，請重試。", "Failed to save avatar. Please try again.", "アバターの保存に失敗しました。再試行してください。", "No se pudo guardar el avatar. Inténtalo de nuevo.", "Échec de l'enregistrement de l'avatar. Réessayez.")
                    } finally { saving = false }
                }
            }) { Text(if (saving) t("正在保存…", "正在儲存…", "Saving…", "保存中…", "Guardando…", "Enregistrement…") else t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer")) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = feedbackClick(onDismiss)) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) }
        }
    )
}
