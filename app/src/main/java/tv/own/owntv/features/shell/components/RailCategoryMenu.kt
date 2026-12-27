package tv.own.owntv.features.shell.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.core.customize.CategoryRestorePlan
import tv.own.owntv.core.customize.categoryRestoreSummary
import tv.own.owntv.core.live.LiveKey
import tv.own.owntv.core.categorylock.SealedCategoryAction
import tv.own.owntv.features.customize.MoveTarget
import tv.own.owntv.features.customize.MoveToCategoryDialog
import tv.own.owntv.features.live.LiveRailItem
import tv.own.owntv.ui.components.TextInputDialog

/**
 * The long-press menu of a category in the Live TV, Movies and Series lists, wired to what each item
 * does to [item]. [onClose] runs after every action but an open Move, and on Back. Lock with PIN / Remove lock goes to
 * [onToggleLock]. Only provider folders can be locked: every other list finds a locked item by its
 * provider folder, so a lock on a custom category would guard that one list and nothing else. A custom
 * one locked already (by a restored backup) still offers Remove lock. On a sealed category Hide, Move
 * and Restore go to [onSealedAction], which asks the PIN first.
 *
 * "Add to a category of mine" on a provider folder picks one of the [linkTargets] (or names a new one,
 * [onNewCategory]) and hands both to [onLinkFolder].
 */
@Composable
internal fun RailCategoryMenu(
    item: LiveRailItem,
    name: String,
    restorePlan: suspend (LiveKey) -> CategoryRestorePlan,
    onHide: (LiveKey) -> Unit,
    onMove: (LiveKey) -> Unit,
    onRestore: (LiveKey) -> Unit,
    onToggleLock: (LiveKey) -> Unit,
    onSealedAction: (LiveKey, SealedCategoryAction) -> Unit,
    linkTargets: List<MoveTarget>,
    onNewCategory: (String) -> Unit,
    onLinkFolder: (folder: LiveKey.Folder, customId: String) -> Unit,
    onClose: () -> Unit,
) {
    val folder = (item.key as? LiveKey.Folder)?.takeIf { !item.sealed }
    // The picker takes the menu's place, and the menu closes with it, so the focus goes back to the category.
    var linking by remember(item.key) { mutableStateOf(false) }
    if (linking && folder != null) {
        LinkFolderPicker(name, linkTargets, onNewCategory, onLink = { onLinkFolder(folder, it); onClose() }, onDismiss = onClose)
        return
    }
    val real = item.key is LiveKey.Folder || item.key is LiveKey.Custom
    val plan by produceState<CategoryRestorePlan?>(null, item.key) { value = restorePlan(item.key) }
    val guarded: (SealedCategoryAction, (LiveKey) -> Unit) -> Unit = { action, run ->
        if (item.sealed) onSealedAction(item.key, action) else run(item.key)
        onClose()
    }
    CategoryContextMenu(
        categoryName = name,
        canHide = real,
        canMove = real,
        onHide = { guarded(SealedCategoryAction.HIDE, onHide) },
        // The menu stays up until the move list is loaded, then hands over to it: the screen closes
        // it in the frame the list opens. A sealed category asks the PIN first, so that path closes.
        onMove = { if (item.sealed) guarded(SealedCategoryAction.MOVE, onMove) else onMove(item.key) },
        // Always offered: the plan is read in the background and only fills in the confirmation.
        resetLabel = stringResource(if (item.key is LiveKey.Custom) R.string.content_category_restore_custom else R.string.content_category_restore_playlist),
        resetLines = plan?.let { categoryRestoreSummary(it, LocalResources.current) },
        onReset = { guarded(SealedCategoryAction.RESTORE, onRestore) },
        onDismiss = onClose,
        locked = when (item.key) {
            is LiveKey.Folder -> item.locked
            is LiveKey.Custom -> true.takeIf { item.locked }
            else -> null
        },
        onToggleLock = { onToggleLock(item.key); onClose() },
        onLinkFolder = folder?.let { { linking = true } },
    )
}

/** The "Move to…" picker for a whole folder; naming a new category comes back to it with that one listed. */
@Composable
private fun LinkFolderPicker(
    folderName: String,
    targets: List<MoveTarget>,
    onNewCategory: (String) -> Unit,
    onLink: (customId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var naming by remember { mutableStateOf(false) }
    if (naming) {
        TextInputDialog(
            title = stringResource(R.string.settings_customize_new_category_title),
            hint = stringResource(R.string.settings_customize_new_category_description),
            confirmLabel = stringResource(R.string.common_create),
            allowBlank = false,
            onConfirm = { onNewCategory(it); naming = false },
            onDismiss = { naming = false },
        )
    } else {
        MoveToCategoryDialog(
            moveTargets = targets, originName = folderName, onNewCategory = { naming = true },
            onMove = { id, _ -> onLink(id) }, onDismiss = onDismiss, linksFolder = true,
        )
    }
}
