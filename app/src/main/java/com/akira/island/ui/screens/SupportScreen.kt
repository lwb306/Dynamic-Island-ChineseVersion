package com.akira.island.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import com.akira.island.R
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile

/** Entry point kept separate from the existing About implementation. */
@Composable
fun SupportAuthorItem(onClick: () -> Unit) {
    GroupItem(
        Pos.Single, Icons.Rounded.Favorite,
        "支持开发者",
        "Telegram 和 Boosty",
        color = Tile.Purple, onClick = onClick,
    ) { Arrow() }
    InfoText("感谢 @uswer1106 帮助改进灵动岛！")
}

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val openError = "无法打开链接"
    fun openLink(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, openError, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, openError, Toast.LENGTH_SHORT).show()
        }
    }

    Page("支持开发者", onBack) {
        InfoText("感谢你支持灵动岛。欢迎在 Telegram 参与讨论，或在 Boosty 支持开发者。")
        Group {
            GroupItem(
                Pos.First, ImageVector.vectorResource(R.drawable.ic_support_telegram), "Telegram",
                "社区和项目动态",
                color = Color(0xFF229ED9),
                onClick = { openLink("https://t.me/+EvAUtTx5Rt84ZWI6") },
            ) { Arrow() }
            GroupItem(
                Pos.Last, ImageVector.vectorResource(R.drawable.ic_support_boosty), "Boosty",
                "支持灵动岛开发",
                color = Color(0xFFF26F35),
                onClick = { openLink("https://boosty.to/dynamicisland") },
            ) { Arrow() }
        }
    }
}
