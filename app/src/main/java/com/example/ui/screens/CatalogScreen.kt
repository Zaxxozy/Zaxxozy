package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PatternCatalog
import com.example.engine.PuzzleEngine
import com.example.model.CubePattern
import com.example.model.CubicSubGroup
import com.example.model.OtherSubGroup
import com.example.model.PuzzleCategory
import com.example.model.PuzzleType
import com.example.ui.components.Puzzle3DCanvas
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceHighest
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StickerYellow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onPuzzleSelected: (PuzzleType) -> Unit,
    onPatternSelected: (CubePattern) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showGuideDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(NeonCyan, ElectricBlue))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = null,
                                tint = DarkBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "CubeSolve",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = when (selectedTab) {
                                    0 -> "ปริศนาทรงลูกบาศก์ & สี่เหลี่ยม"
                                    1 -> "ปริศนาทรงเรขาคณิตอื่น ๆ"
                                    else -> "ลวดลายสวยงาม (3×3×3 เท่านั้น)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showGuideDialog = true },
                        modifier = Modifier.testTag("guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "คู่มือสัญลักษณ์การบิด",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                    label = { Text("ทรงลูกบาศก์", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_cubic"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkBackground,
                        selectedTextColor = NeonCyan,
                        indicatorColor = NeonCyan,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Category, contentDescription = null) },
                    label = { Text("ปริศนาอื่น ๆ", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_other"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkBackground,
                        selectedTextColor = NeonCyan,
                        indicatorColor = NeonCyan,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text("ลวดลาย", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_patterns"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkBackground,
                        selectedTextColor = NeonCyan,
                        indicatorColor = NeonCyan,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> CubicCatalogTab(onPuzzleSelected = onPuzzleSelected)
                1 -> OtherCatalogTab(onPuzzleSelected = onPuzzleSelected)
                else -> PatternsCatalogTab(onPatternSelected = onPatternSelected)
            }
        }
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            containerColor = DarkSurface,
            title = {
                Text("สัญลักษณ์มาตรฐาน (Notation)", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• R, L, U, D, F, B = หมุนตามเข็มนาฬิกา 90°", color = TextSecondary, fontSize = 13.sp)
                    Text("• เครื่องหมาย ' (Prime) เช่น R', U' = หมุนทวนเข็มนาฬิกา 90°", color = TextSecondary, fontSize = 13.sp)
                    Text("• เลข 2 เช่น F2, U2 = หมุนครึ่งรอบ 180°", color = TextSecondary, fontSize = 13.sp)
                    Text("• Rw / Uw = หมุน 2 ชั้นพร้อมกัน (4×4 ขึ้นไป)", color = TextSecondary, fontSize = 13.sp)
                    Text("• M, E, S = หมุนแกนกลาง (Middle Slices)", color = TextSecondary, fontSize = 13.sp)
                    Text("• ขอบเขตความสามารถ: 3×3×3 ใช้ Kociemba Two-Phase หาจำนวนบิดที่สั้นและเร็วที่สุด", color = NeonCyan, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) {
                    Text("เข้าใจแล้ว", color = NeonCyan)
                }
            }
        )
    }
}

@Composable
private fun CubicCatalogTab(onPuzzleSelected: (PuzzleType) -> Unit) {
    val cubicPuzzles = remember { PuzzleType.entries.filter { it.category == PuzzleCategory.CUBIC } }
    val standardOthers = remember {
        cubicPuzzles.filter { it.cubicSubGroup == CubicSubGroup.STANDARD && !it.isFeatured }
    }
    val featured = PuzzleType.CUBE_3X3
    val cuboids = remember { cubicPuzzles.filter { it.cubicSubGroup == CubicSubGroup.CUBOIDS } }
    val specials = remember { cubicPuzzles.filter { it.cubicSubGroup == CubicSubGroup.SPECIAL } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionTitle(
                title = CubicSubGroup.STANDARD.titleTh,
                subtitle = "เลือกรูบิคมาตรฐานที่ต้องการแก้ปริศนา"
            )
        }
        // Featured Centered 3x3x3 Hero Card
        item {
            FeaturedPuzzleCard(
                puzzleType = featured,
                badgeText = "ยอดนิยม • Kociemba 2-Phase",
                onClick = { onPuzzleSelected(featured) }
            )
        }
        // Other standard sizes in 2x2 grid rows
        item {
            PuzzleGridRows(puzzles = standardOthers, columns = 2, onPuzzleSelected = onPuzzleSelected)
        }

        item {
            SectionTitle(
                title = CubicSubGroup.CUBOIDS.titleTh,
                subtitle = "ปริศนาทรงสี่เหลี่ยมผืนผ้าหลายสัดส่วน"
            )
        }
        item {
            PuzzleGridRows(puzzles = cuboids, columns = 3, onPuzzleSelected = onPuzzleSelected)
        }

        item {
            SectionTitle(
                title = CubicSubGroup.SPECIAL.titleTh,
                subtitle = "รูบิคแบบไม่มีแกนกลาง (รองรับ Void Parity)"
            )
        }
        item {
            PuzzleGridRows(puzzles = specials, columns = 1, onPuzzleSelected = onPuzzleSelected)
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun OtherCatalogTab(onPuzzleSelected: (PuzzleType) -> Unit) {
    val otherPuzzles = remember { PuzzleType.entries.filter { it.category == PuzzleCategory.OTHER } }
    val dodeca = remember { otherPuzzles.filter { it.otherSubGroup == OtherSubGroup.DODECAHEDRON } }
    val pyramid = PuzzleType.PYRAMINX
    val diagonal = remember { otherPuzzles.filter { it.otherSubGroup == OtherSubGroup.DIAGONAL } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionTitle(
                title = OtherSubGroup.PYRAMID.titleTh,
                subtitle = "ปริศนาพีระมิด 4 หน้า โดดเด่นตรงกลาง"
            )
        }
        item {
            FeaturedPuzzleCard(
                puzzleType = pyramid,
                badgeText = "ทรงพีระมิด • Optimal Solver",
                onClick = { onPuzzleSelected(pyramid) }
            )
        }

        item {
            SectionTitle(
                title = OtherSubGroup.DODECAHEDRON.titleTh,
                subtitle = "ปริศนาทรงสิบสองหน้า 5 เหลี่ยม"
            )
        }
        item {
            PuzzleGridRows(puzzles = dodeca, columns = 3, onPuzzleSelected = onPuzzleSelected)
        }

        item {
            SectionTitle(
                title = OtherSubGroup.DIAGONAL.titleTh,
                subtitle = "ปริศนาลูกบาศก์ที่บิดตามแกนทแยงมุม"
            )
        }
        item {
            PuzzleGridRows(puzzles = diagonal, columns = 3, onPuzzleSelected = onPuzzleSelected)
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun PatternsCatalogTab(onPatternSelected: (CubePattern) -> Unit) {
    val categories = remember { listOf("ทั้งหมด") + PatternCatalog.patterns.map { it.categoryTh }.distinct() }
    var selectedCategory by rememberSaveable { mutableStateOf("ทั้งหมด") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "ทั้งหมด") PatternCatalog.patterns
        else PatternCatalog.patterns.filter { it.categoryTh == selectedCategory }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                color = NeonCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "รองรับเฉพาะรูบิคขนาด 3×3×3 เท่านั้น",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "แตะเลือกลายจาก ${PatternCatalog.patterns.size} แบบ เพื่อดูขั้นตอนบิดจากลูกบาศก์ที่เรียงเสร็จแล้ว",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val isSel = cat == selectedCategory
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = DarkSurfaceElevated,
                            selectedContainerColor = NeonCyan.copy(alpha = 0.20f),
                            labelColor = TextSecondary,
                            selectedLabelColor = NeonCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSel,
                            borderColor = DarkBorder,
                            selectedBorderColor = NeonCyan
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { pattern ->
            PatternCard(pattern = pattern, onClick = { onPatternSelected(pattern) })
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun FeaturedPuzzleCard(
    puzzleType: PuzzleType,
    badgeText: String,
    onClick: () -> Unit
) {
    val solved = remember(puzzleType) { PuzzleEngine.solvedState(puzzleType) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("puzzle_card_${puzzleType.name}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(NeonCyan.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = NeonCyan.copy(alpha = 0.16f),
                shape = CircleShape
            ) {
                Text(
                    text = badgeText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Puzzle3DCanvas(
                    state = solved,
                    yawDeg = -34f,
                    pitchDeg = 25f,
                    zoomFactor = 1.15f
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = puzzleType.displayName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = TextPrimary
            )
            Text(
                text = puzzleType.subtitleTh,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = NeonCyan,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ลงสี / แก้ปริศนา",
                        color = DarkBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = DarkBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PuzzleGridRows(
    puzzles: List<PuzzleType>,
    columns: Int,
    onPuzzleSelected: (PuzzleType) -> Unit
) {
    val rows = remember(puzzles, columns) { puzzles.chunked(columns) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (rowItems in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (item in rowItems) {
                    SmallPuzzleCard(
                        puzzleType = item,
                        onClick = { onPuzzleSelected(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SmallPuzzleCard(
    puzzleType: PuzzleType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val solved = remember(puzzleType) { PuzzleEngine.solvedState(puzzleType) }
    Card(
        modifier = modifier
            .testTag("puzzle_card_${puzzleType.name}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Puzzle3DCanvas(
                    state = solved,
                    yawDeg = -34f,
                    pitchDeg = 25f,
                    zoomFactor = 1.08f
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = puzzleType.displayName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = puzzleType.subtitleTh,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PatternCard(
    pattern: CubePattern,
    onClick: () -> Unit
) {
    val previewState = remember(pattern.id) { PatternCatalog.getPreviewState(pattern) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pattern_card_${pattern.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DarkSurfaceHighest,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "#${pattern.id}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = NeonCyan
                    )
                }
                Text(
                    text = "${pattern.moves.size} ขั้น",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = StickerYellow
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
                contentAlignment = Alignment.Center
            ) {
                Puzzle3DCanvas(
                    state = previewState,
                    yawDeg = -34f,
                    pitchDeg = 25f,
                    zoomFactor = 1.12f
                )
            }
            Text(
                text = pattern.nameTh,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = pattern.nameEn,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
