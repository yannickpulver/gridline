package com.yannickpulver.gridline.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.preat.peekaboo.image.picker.ResizeOptions
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import com.yannickpulver.gridline.data.MAX_IMAGE_HEIGHT

@Composable
actual fun PhotoPickerWrapper(addImages: (List<Pair<ByteArray, String>>) -> Unit, content: @Composable (onClick: (() -> Unit)) -> Unit) {
    val scope = rememberCoroutineScope()

    val multipleImagePicker = rememberImagePickerLauncher(
        // Optional: Set a maximum selection limit, e.g., SelectionMode.Multiple(maxSelection = 5).
        // Default: No limit, depends on system's maximum capacity.
        selectionMode = SelectionMode.Multiple(),
        scope = scope,
        onResult = { addImages(it.map { it to "jpg" }) },
        // Big enough for resizeImage to scale it to Instagram size afterwards
        resizeOptions = ResizeOptions(MAX_IMAGE_HEIGHT, MAX_IMAGE_HEIGHT)
    )

    content { multipleImagePicker.launch() }
}
