package ai.devcodex.agent.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ai.devcodex.agent.AppViewModel
import ai.devcodex.agent.data.WorkspaceRepo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(vm: AppViewModel) {
    val repo = remember { vm.workspaceRepo }
    var currentDir by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(repo.list("")) }
    var preview by remember { mutableStateOf<WorkspaceRepo.Entry?>(null) }
    var refresh by remember { mutableStateOf(0) }
    // v0.4.7 修"文件消失"：工作区目录切换（settings.workspaceDir）也要触发重读——
    // 否则设置里换了根目录，本页仍显示旧目录内容，用户以为文件丢了
    val wsDir by vm.settings.collectAsState(
        initial = ai.devcodex.agent.data.AppSettings(),
    )
    androidx.compose.runtime.LaunchedEffect(currentDir, refresh, wsDir.workspaceDir) {
        entries = repo.list(currentDir)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            repo.import(uri).onSuccess { refresh++ }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // v0.4.11 全屏沉浸式：紧凑 header（44dp）替代 TopAppBar——列表多一屏内容，
            // 返回按钮仅在子目录显示，手势返回随时可用
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp,
            ) {
                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    if (currentDir.isNotBlank()) {
                        IconButton(onClick = {
                            val parent = currentDir.substringBeforeLast('/')
                            currentDir = if (parent == currentDir) "" else parent
                        }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", Modifier.size(20.dp)) }
                    }
                    Text(
                        if (currentDir.isBlank()) "工作区" else currentDir,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    var showNewMenu by remember { mutableStateOf(false) }
                    var showNewFile by remember { mutableStateOf(false) }
                    var showNewDir by remember { mutableStateOf(false) }
                    IconButton(onClick = { showNewMenu = true }) { Icon(Icons.Filled.Add, "新建", Modifier.size(20.dp)) }
                    DropdownMenu(expanded = showNewMenu, onDismissRequest = { showNewMenu = false }) {
                        DropdownMenuItem(text = { Text("新建文件") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp)) }, onClick = { showNewMenu = false; showNewFile = true })
                        DropdownMenuItem(text = { Text("新建文件夹") }, leadingIcon = { Icon(Icons.Filled.Folder, null, Modifier.size(18.dp)) }, onClick = { showNewMenu = false; showNewDir = true })
                    }
                    if (showNewFile || showNewDir) {
                        var name by remember(showNewFile, showNewDir) { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showNewFile = false; showNewDir = false },
                            title = { Text(if (showNewFile) "新建文件" else "新建文件夹") },
                            text = {
                                OutlinedTextField(
                                    value = name, onValueChange = { name = it },
                                    label = { Text("名称") },
                                    singleLine = true,
                                    supportingText = { Text("在 " + (currentDir.ifBlank { "工作区根目录" }) + " 下创建") },
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    if (name.isNotBlank()) {
                                        val path = (currentDir.ifBlank { "" }) + (if (currentDir.isNotBlank()) "/" else "") + name.trim()
                                        val ok = if (showNewFile) repo.createFile(path) else repo.createDir(path)
                                        if (ok) refresh++ else vm.toast.value = "创建失败（可能已存在）"
                                    }
                                    showNewFile = false; showNewDir = false
                                }) { Text("创建") }
                            },
                            dismissButton = { TextButton(onClick = { showNewFile = false; showNewDir = false }) { Text("取消") } },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { picker.launch("*/*") }) {
                Icon(Icons.Filled.UploadFile, "上传文件")
            }
        },
    ) { padding ->
        if (entries.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
                Text("工作区是空的", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "点右下角上传文件（文档/代码/图片…）。" +
                        "上传后：\n· 聊天输入栏 📎 可引用文件让 AI 处理\n" +
                        "· AI 工具用相对路径即可读写（fs_read \"文件名\"）\n" +
                        "· 高危路径操作仍需你的授权",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            // v0.4.17 Operit FileManager 同款：路径栏（横向滚动靠末尾）+ 隐藏文件/排序/新建/刷新
            // + 快速路径 FilterChip + 紧凑列表行（长按弹删除菜单）
            Column(Modifier.fillMaxSize().padding(padding)) {
                var showHidden by remember { mutableStateOf(false) }
                var sortMode by remember { mutableStateOf(0) }
                var showSort by remember { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    val pathScroll = rememberScrollState()
                    Text(
                        "/" + currentDir,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f).horizontalScroll(pathScroll),
                    )
                    LaunchedEffect(currentDir) { runCatching { pathScroll.scrollTo(pathScroll.maxValue) } }
                    // 隐藏文件切换（状态提升至 Column）
                    IconButton(onClick = { showHidden = !showHidden }) {
                        Icon(
                            if (showHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            if (showHidden) "隐藏点文件" else "显示点文件", Modifier.size(18.dp),
                            tint = if (showHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // 排序菜单
                    Box {
                        IconButton(onClick = { showSort = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, "排序", Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                            listOf(0 to "按名称", 1 to "按大小", 2 to "按修改时间").forEach { (m, label) ->
                                DropdownMenuItem(text = { Text(label + if (sortMode == m) " ✓" else "") },
                                    onClick = { sortMode = m; showSort = false })
                            }
                        }
                    }
                    var showQuickNew by remember { mutableStateOf(false) }
                    IconButton(onClick = { showQuickNew = true }) {
                        Icon(Icons.Filled.Add, "新建", Modifier.size(18.dp))
                    }
                    if (showQuickNew) {
                        AlertDialog(
                            onDismissRequest = { showQuickNew = false },
                            title = { Text("新建（在当前目录）") },
                            text = { Text("使用顶部「新建」菜单创建文件或文件夹") },
                            confirmButton = { TextButton(onClick = { showQuickNew = false }) { Text("知道了") } },
                        )
                    }
                    IconButton(onClick = { refresh++ }) {
                        Icon(Icons.Filled.Refresh, "刷新", Modifier.size(18.dp))
                    }
                }
                // 快速路径 chips（工作区/Linux 视角）
                androidx.compose.foundation.lazy.LazyRow(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        androidx.compose.material3.FilterChip(
                            selected = currentDir.isBlank(),
                            onClick = { currentDir = "" },
                            label = { Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Icon(Icons.Filled.Folder, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("工作区") } },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                    if (currentDir.isNotBlank()) {
                        item {
                            androidx.compose.material3.FilterChip(
                                selected = false,
                                onClick = { currentDir = "" },
                                label = { Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("返回根") } },
                            )
                        }
                    }
                }
                // 紧凑文件列表（Operit FileListItem 同款：20dp 图标+bodyMedium+长按删除）
                val filtered = if (showHidden) entries else entries.filter { !it.name.startsWith(".") }
                val sorted = when (sortMode) {
                    1 -> filtered.sortedByDescending { it.size }
                    2 -> filtered.sortedByDescending { it.modified }
                    else -> filtered.sortedBy { it.name.lowercase() }
                }
                var menuFor by remember { mutableStateOf<String?>(null) }
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    items(sorted, key = { it.relativePath }) { e ->
                        Box {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                    .combinedClickable(
                                        onClick = { if (e.isDir) currentDir = e.relativePath else preview = e },
                                        onLongClick = { menuFor = e.relativePath },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (e.isDir) Icons.Filled.Folder else fileIconFor(e.name),
                                    null, Modifier.size(20.dp),
                                    tint = if (e.isDir) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    e.name + "  " + (if (e.isDir) "" else repo.formatSize(e.size)),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    repo.formatDate(e.modified),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(expanded = menuFor == e.relativePath, onDismissRequest = { menuFor = null }) {
                                DropdownMenuItem(
                                    text = { Text("删除") },
                                    leadingIcon = { Icon(Icons.Filled.Delete, "删除", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error) },
                                    onClick = { repo.delete(e.relativePath); refresh++; menuFor = null },
                                )
                            }
                        }
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    // 文件预览（大卡片 BottomSheet：文本/代码可滚+图片直读+复制引用/删除）
    preview?.let { e ->
        ModalBottomSheet(onDismissRequest = { preview = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(
                        if (e.isDir) Icons.Filled.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                        null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${repo.formatSize(e.size)} · ${repo.formatDate(e.modified)} · ${e.relativePath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                val isImg = e.file.extension.lowercase() in listOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
                if (isImg) {
                    val bmp = remember(e) { repo.readImage(e) }
                    if (bmp != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = e.name,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        )
                    } else Text("（图片解码失败）", style = MaterialTheme.typography.bodySmall)
                } else if (repo.isTextFile(e)) {
                    val content = WorkspaceRepo.textPreview(e.file)
                    val isDiff = e.file.extension.lowercase() in listOf("diff", "patch") || content.trimStart().startsWith("@@ -") || (content.lines().firstOrNull()?.startsWith("--- ") == true && content.contains("@@ "))
                    val isCode = e.file.extension.lowercase() in listOf("kt", "kts", "java", "py", "js", "jsx", "ts", "tsx", "c", "h", "cpp", "hpp", "cc", "m", "swift", "go", "rs", "php", "rb", "sql", "sh", "bash", "zsh", "json", "xml", "yaml", "yml", "toml", "ini", "cfg", "css", "scss", "html", "htm", "vue", "dart")
                    if (isDiff) {
                        // GitHub 式 Diff 渲染：+绿 -红 @@ 蓝分割行
                        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                            content.lines().take(4000).forEach { line ->
                                val bg = when {
                                    line.startsWith("+") -> androidx.compose.ui.graphics.Color(0xFF1B4721)
                                    line.startsWith("-") -> androidx.compose.ui.graphics.Color(0xFF5D1B1B)
                                    line.startsWith("@@") -> androidx.compose.ui.graphics.Color(0xFF123A5D)
                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                }
                                val fg = when {
                                    line.startsWith("+") -> androidx.compose.ui.graphics.Color(0xFF7EE787)
                                    line.startsWith("-") -> androidx.compose.ui.graphics.Color(0xFFFF7B72)
                                    line.startsWith("@@") -> androidx.compose.ui.graphics.Color(0xFF79C0FF)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Text(
                                    line.ifBlank { " " },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.bodySmall.fontSize * 0.85f),
                                    color = fg,
                                    modifier = Modifier.fillMaxWidth().background(bg).padding(horizontal = 8.dp, vertical = 0.5.dp),
                                )
                            }
                        }
                    } else if (isCode) {
                        // v0.4.7 AndroidHarness 风格代码预览：行号列 + GitHub 配色 + 语言/行数统计栏
                        val lang = e.file.extension.lowercase().uppercase().ifBlank { "TEXT" }
                        val allLines = content.lines()
                        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                            Row(
                                Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF161B22)).padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                            ) {
                                Text(lang, style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color(0xFF79C0FF), fontFamily = FontFamily.Monospace)
                                Text("${allLines.size} 行 · ${repo.formatSize(e.size)}", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color(0xFF8B949E), fontFamily = FontFamily.Monospace)
                            }
                            Column(
                                Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                                    .background(androidx.compose.ui.graphics.Color(0xFF0D1117)).padding(vertical = 4.dp),
                            ) {
                                val kwR = Regex("\\b(fun|val|var|class|object|interface|if|else|for|while|return|import|package|public|private|protected|static|final|void|def|let|const|struct|enum|fn|match|async|await|try|catch|throw|new|extends|implements|with|yield|lambda)\\b")
                                val numR = Regex("\\b(0x[0-9a-fA-F]+|\\d+\\.?\\d*[fFlLdD]?)\\b")
                                val boolR = Regex("\\b(true|false|null|None|nil|undefined|this|self|super)\\b")
                                val strR = Regex("\"[^\"]*\"|'[^']*'|`[^`]*`")
                                val cmtR = Regex("//.*$|#.*$")
                                allLines.take(3000).forEachIndexed { ln, line ->
                                    Row(Modifier.fillMaxWidth()) {
                                        Text(
                                            "${ln + 1}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.bodySmall.fontSize * 0.85f),
                                            color = androidx.compose.ui.graphics.Color(0xFF484F58),
                                            modifier = Modifier.width(44.dp).background(androidx.compose.ui.graphics.Color(0xFF010409)).padding(end = 8.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                                        )
                                        data class Span(val start: Int, val end: Int, val color: androidx.compose.ui.graphics.Color, val text: String)
                                        val spans = buildList {
                                            cmtR.findAll(line).forEach { add(Span(it.range.first, it.range.last, androidx.compose.ui.graphics.Color(0xFF8B949E), it.value)) }
                                            strR.findAll(line).forEach { add(Span(it.range.first, it.range.last, androidx.compose.ui.graphics.Color(0xFFA5D6FF), it.value)) }
                                            kwR.findAll(line).forEach { add(Span(it.range.first, it.range.last, androidx.compose.ui.graphics.Color(0xFFFF7B72), it.value)) }
                                            boolR.findAll(line).forEach { add(Span(it.range.first, it.range.last, androidx.compose.ui.graphics.Color(0xFF79C0FF), it.value)) }
                                            numR.findAll(line).forEach { add(Span(it.range.first, it.range.last, androidx.compose.ui.graphics.Color(0xFFD2A8FF), it.value)) }
                                        }.sortedBy { it.start }
                                        val annotated = androidx.compose.ui.text.buildAnnotatedString {
                                            var pos = 0
                                            for (sp in spans) {
                                                if (sp.start >= pos && sp.start < line.length) {
                                                    if (sp.start > pos) append(line.substring(pos, sp.start))
                                                    withStyle(androidx.compose.ui.text.SpanStyle(color = sp.color)) { append(sp.text) }
                                                    pos = sp.end + 1
                                                }
                                            }
                                            if (pos < line.length) append(line.substring(pos))
                                        }
                                        Text(
                                            if (annotated.isEmpty()) androidx.compose.ui.text.AnnotatedString(" ") else annotated,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.bodySmall.fontSize * 0.85f, color = androidx.compose.ui.graphics.Color(0xFFC9D1D9)),
                                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                    } else if (e.file.extension.lowercase() in listOf("md", "markdown", "txt")) {
                        // Markdown 预览走 M3L（表格/代码/LaTeX 完整渲染）
                        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                            ai.devcodex.agent.m3l.MixedMarkdownLatex(
                                text = content,
                                textColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        Text(
                            content,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                } else {
                    Text(
                        "（二进制文件，AI 可通过路径访问：${e.relativePath}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    val clipboard = LocalClipboardManager.current
                    TextButton(onClick = { clipboard.setText(AnnotatedString("@${e.name}")); vm.toast.value = "已复制引用" }) { Text("复制引用") }
                    TextButton(onClick = { repo.delete(e.relativePath); preview = null; refresh++ }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                    androidx.compose.material3.Button(onClick = { preview = null }) { Text("关闭") }
                }
            }
        }
    }
}

/** v0.4.17 Operit getFileIcon 同款：按扩展名给图标 */
private fun fileIconFor(name: String): androidx.compose.ui.graphics.vector.ImageVector = when {
    listOf("html", "htm", "js", "ts", "kt", "java", "py", "css", "json").any { name.endsWith(it, true) } -> Icons.Filled.Code
    listOf("png", "jpg", "jpeg", "webp", "gif", "bmp").any { name.endsWith(it, true) } -> Icons.Filled.Image
    name.endsWith(".md", true) || name.endsWith(".txt", true) -> Icons.Filled.Description
    name.endsWith(".zip", true) || name.endsWith(".tar", true) || name.endsWith(".gz", true) || name.endsWith(".apk", true) -> Icons.Filled.Archive
    else -> Icons.AutoMirrored.Filled.InsertDriveFile
}
