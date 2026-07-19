package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Drama
import com.example.ui.theme.PrimaryCoral
import com.example.ui.theme.PrimaryGold
import com.example.viewmodel.DramaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiverseScreen(
    viewModel: DramaViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dramas by viewModel.allDramas.collectAsStateWithLifecycle()
    val balance by viewModel.userBalance.collectAsStateWithLifecycle(initialValue = null)

    // Selection States
    var selectedDrama by remember { mutableStateOf<Drama?>(null) }
    var selectedEra by remember { mutableStateOf("cyberpunk") }
    var selectedTwist by remember { mutableStateOf("villain") }

    // Generation States
    var isGenerating by remember { mutableStateOf(false) }
    var generationPhase by remember { mutableStateOf(0) }
    var showResult by remember { mutableStateOf(false) }
    var generatedScriptTitle by remember { mutableStateOf("") }
    var generatedScriptText by remember { mutableStateOf("") }

    // Screen Shake effect for sci-fi warp
    val warpShakeAnim = remember { Animatable(0f) }

    // Initialize selected drama once loaded
    LaunchedEffect(dramas) {
        if (selectedDrama == null && dramas.isNotEmpty()) {
            selectedDrama = dramas.first()
        }
    }

    val eras = listOf(
        EraOption("cyberpunk", "Cyberpunk 3050", "🤖", Color(0xFF00F0FF), "Tương lai công nghệ cao, ánh đèn neon, trí tuệ nhân tạo & nâng cấp cơ thể"),
        EraOption("prehistoric", "Tiền Sử Khủng Long", "🦖", Color(0xFFFF9800), "Kỷ Jura hoang dã, săn bắt sinh tồn, thuần hóa khủng long bạo chúa"),
        EraOption("fantasy", "Fantasy Phép Thuật", "🧙‍♂️", Color(0xFF9C27B0), "Thế giới phép thuật ma thuật, đũa thần, hội pháp sư & rồng lửa cổ xưa"),
        EraOption("zombie", "Zombie Hậu Tận Thế", "🧟", Color(0xFF4CAF50), "Trái Đất hoang tàn sau đại dịch, thây ma tiến hóa bủa vây nghẹt thở"),
        EraOption("dynasty", "Cổ Đại Tam Quốc", "⚔️", Color(0xFFE91E63), "Khói lửa vương triều chiến quốc, mưu kế thần sầu, đấu tướng công thành")
    )

    val twists = listOf(
        TwistOption("villain", "Nhân vật chính là Kẻ Phản Diện 😈", "Mọi hành động anh hùng trước đây thực ra là mưu đồ thống trị thế giới tinh vi."),
        TwistOption("astronaut", "Có sự xuất hiện của Phi Hành Gia Vũ Trụ 👨‍🚀", "Một nhà du hành thời gian từ tương lai lạc vào thay đổi lịch sử."),
        TwistOption("cat_dream", "Tất cả chỉ là giấc mơ của Hoàng Thượng (mèo) 🐱", "Cốt truyện kết thúc dở khóc dở cười vì chú mèo bỗng thức giấc đòi ăn."),
        TwistOption("love_polygon", "Mối tình tay năm kịch tính rung chuyển vũ trụ 💔", "Các nhân vật tranh đoạt tình cảm của nhau bằng sức mạnh tối thượng.")
    )

    // Base background colors
    val darkCosmicBg = Color(0xFF0C0A12)
    val cardBg = Color(0xFF161420)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(darkCosmicBg)
    ) {
        // Star particle background simulation using static canvas or styled container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0C0A12),
                            Color(0xFF151025),
                            Color(0xFF09080E)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    translationX = warpShakeAnim.value
                }
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RẠP CHIẾU ĐA VŨ TRỤ AI",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Du hành thời không & tái cấu trúc kịch bản",
                        fontSize = 11.sp,
                        color = PrimaryCoral,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Coin Wallet Display
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF2E1A22))
                        .border(1.dp, PrimaryCoral.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🪙", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${balance?.coins ?: 0}",
                        color = PrimaryGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Divider(color = Color.White.copy(alpha = 0.08f))

            if (!showResult && !isGenerating) {
                // Interactive Setup Stage
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Step 1: Pick Drama
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(PrimaryCoral.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("1", color = PrimaryCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chọn tác phẩm muốn du hành",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(dramas) { drama ->
                                val isSelected = selectedDrama?.id == drama.id
                                Column(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .clickable { selectedDrama = drama }
                                        .graphicsLayer {
                                            scaleX = if (isSelected) 1.05f else 0.95f
                                            scaleY = if (isSelected) 1.05f else 0.95f
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(90.dp, 120.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) PrimaryCoral else Color.White.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                    ) {
                                        AsyncImage(
                                            model = drama.coverUrl,
                                            contentDescription = drama.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(PrimaryCoral.copy(alpha = 0.15f))
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = drama.title,
                                        color = if (isSelected) PrimaryCoral else Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Step 2: Select Era
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(PrimaryCoral.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("2", color = PrimaryCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chọn Kỷ Nguyên / Không Gian",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            eras.forEach { era ->
                                val isSelected = selectedEra == era.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) era.themeColor.copy(alpha = 0.12f) else cardBg)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) era.themeColor else Color.White.copy(alpha = 0.05f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedEra = era.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(era.emoji, fontSize = 28.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = era.name,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = era.desc,
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedEra = era.id },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = era.themeColor,
                                            unselectedColor = Color.White.copy(alpha = 0.3f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Step 3: Choose Twist
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(PrimaryCoral.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("3", color = PrimaryCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lựa chọn biến số cốt truyện lập dị",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            twists.forEach { twist ->
                                val isSelected = selectedTwist == twist.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) PrimaryCoral.copy(alpha = 0.12f) else cardBg)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) PrimaryCoral else Color.White.copy(alpha = 0.05f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedTwist = twist.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = twist.title,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = twist.desc,
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedTwist = twist.id },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = PrimaryCoral,
                                            unselectedColor = Color.White.copy(alpha = 0.3f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Interactive Soundboard Panel at the very bottom of setup (Extra high immersion!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F0D16))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "📡 BỘ PHÁT HIỆU ỨNG CHIỀU KHÔNG GIAN (MOCK SFX)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sfxs = listOf(
                            "⚡ Lượng tử" to 0xFF00F0FF,
                            "🦖 Khủng long" to 0xFFFF9800,
                            "🔮 Pháp thuật" to 0xFF9C27B0,
                            "🧟 Zombie" to 0xFF4CAF50
                        )

                        sfxs.forEach { (name, colorHex) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(colorHex).copy(alpha = 0.15f))
                                    .border(1.dp, Color(colorHex).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        coroutineScope.launch {
                                            // Shake screen as a cute tactile feedback
                                            repeat(6) { i ->
                                                warpShakeAnim.animateTo(
                                                    targetValue = if (i % 2 == 0) 10f else -10f,
                                                    animationSpec = tween(durationMillis = 50)
                                                )
                                            }
                                            warpShakeAnim.animateTo(0f)
                                        }
                                        Toast.makeText(context, "Phát thành công SFX: $name 🎶", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(colorHex))
                            }
                        }
                    }
                }

                // Launch Travel Button Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F0D16))
                        .padding(16.dp)
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val buttonScale by animateFloatAsState(if (isPressed) 0.94f else 1f)

                    Button(
                        onClick = {
                            val userCoins = balance?.coins ?: 0
                            if (userCoins < 10) {
                                Toast.makeText(context, "Bạn không đủ 10 xu! Vui lòng vào Điểm danh/Vòng quay để kiếm thêm 🪙", Toast.LENGTH_LONG).show()
                            } else {
                                viewModel.deductCoins(10,
                                    onSuccess = {
                                        isGenerating = true
                                        generationPhase = 1
                                        showResult = false
                                        coroutineScope.launch {
                                            // Stage 1: Connecting Quantum
                                            delay(1500)
                                            generationPhase = 2
                                            // Shake screen for hyper-drive simulation
                                            repeat(10) { i ->
                                                warpShakeAnim.animateTo(
                                                    targetValue = if (i % 2 == 0) 15f else -15f,
                                                    animationSpec = tween(durationMillis = 60)
                                                )
                                            }
                                            warpShakeAnim.animateTo(0f)

                                            // Stage 2: Syncing timelines
                                            delay(1800)
                                            generationPhase = 3
                                            delay(1500)

                                            // Final Stage: Complete
                                            generationPhase = 4
                                            delay(800)

                                            // Generate script
                                            val dramaTitle = selectedDrama?.title ?: "Tác phẩm"
                                            val eraName = eras.firstOrNull { it.id == selectedEra }?.name ?: "Kỷ Nguyên Mới"

                                            val aiScript = viewModel.generateMultiverseScript(dramaTitle, selectedEra, selectedTwist)
                                            if (aiScript.isNotEmpty()) {
                                                generatedScriptTitle = "🎬 [Kịch Bản Đa Vũ Trụ AI] $dramaTitle chuyển thể $eraName"
                                                generatedScriptText = aiScript
                                                Toast.makeText(context, "Đã tạo kịch bản 100% REAL bằng trí tuệ nhân tạo Gemini! 🤖✨", Toast.LENGTH_LONG).show()
                                            } else {
                                                generatedScriptTitle = "🎬 [Kịch Bản Đa Vũ Trụ] $dramaTitle chuyển thể $eraName"
                                                generatedScriptText = generateScenarioText(dramaTitle, selectedEra, selectedTwist)
                                            }

                                            isGenerating = false
                                            showResult = true
                                        }
                                    },
                                    onFailure = {
                                        Toast.makeText(context, "Giao dịch lượng tử thất bại. Vui lòng thử lại!", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryCoral),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Cyclone, contentDescription = null, tint = Color.White)
                            Text(
                                text = "KÍCH HOẠT CỔNG THỜI KHÔNG (Chi phí: 10 Xu)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (isGenerating) {
                // Ultra Immersive Quantum Portal Warp Animation Screen
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val infiniteTransition = rememberInfiniteTransition()
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        )
                    )
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.25f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(220.dp)
                        ) {
                            // Spinning Cyber-Portal Rings
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .rotate(rotation)
                                    .border(
                                        width = 4.dp,
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                PrimaryCoral,
                                                Color(0xFF00F0FF),
                                                PrimaryGold,
                                                PrimaryCoral
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .size(150.dp)
                                    .rotate(-rotation * 1.5f)
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                Color(0xFF9C27B0),
                                                Color(0xFF00F0FF),
                                                Color(0xFF4CAF50)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )

                            // Glowing core
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.White, PrimaryCoral.copy(alpha = 0.8f), Color.Transparent)
                                        ),
                                        shape = CircleShape
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(36.dp))

                        // Custom phase text displaying realistic quantum computing logs
                        Text(
                            text = when (generationPhase) {
                                1 -> "📡 ĐANG KẾT NỐI MÁY CHỦ LƯỢNG TỬ..."
                                2 -> "🎛️ ĐANG PHÂN TÍCH CỐT TRUYỆN GỐC & TÁCH NỀN CẢNH..."
                                3 -> "🌀 ĐỒNG BỘ DÒNG THỜI GIAN ĐA VŨ TRỤ..."
                                else -> "✨ HOÀN TẤT THỜI ĐẠI MỚI! KHỞI TẠO BẢN DỊCH..."
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = when (generationPhase) {
                                1 -> "Thiết lập đường truyền siêu không gian ổn định 1024-bit..."
                                2 -> "Đang bẻ cong trường không gian quanh nhân vật chính..."
                                3 -> "Dịch chuyển dữ liệu lịch sử và tái tạo cấu trúc vật lý..."
                                else -> "Cổng lượng tử mở thành công. Kịch bản thế hệ mới sẵn sàng!"
                            },
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        LinearProgressIndicator(
                            color = PrimaryCoral,
                            trackColor = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            } else {
                // Multiverse Cinematic Screenplay Storyboard View
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, PrimaryCoral.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "✨ BẢN CHUYỂN THỂ THÀNH CÔNG ✨",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryGold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PrimaryGold.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .padding(vertical = 4.dp),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = generatedScriptTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            // Decorative visual panel
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF22113A), Color(0xFF0F0E24))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                // Background graphic / selected drama
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(70.dp, 100.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    ) {
                                        AsyncImage(
                                            model = selectedDrama?.coverUrl,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "CHIỀU KHÔNG GIAN KẾT NỐI",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.4f)
                                        )
                                        Text(
                                            text = eras.firstOrNull { it.id == selectedEra }?.name ?: "",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = eras.firstOrNull { it.id == selectedEra }?.themeColor ?: Color.White
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Biến cốt truyện: ${twists.firstOrNull { it.id == selectedTwist }?.title}",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.7f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Divider(color = Color.White.copy(alpha = 0.08f))

                            // Script content
                            Text(
                                text = generatedScriptText,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 21.sp,
                                textAlign = TextAlign.Justify
                            )
                        }
                    }

                    // Share, play and back controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showResult = false
                                selectedDrama = dramas.firstOrNull()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chuyển Thể Tiếp", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                Toast.makeText(context, "Đã lưu kịch bản vào bộ nhớ lưu trữ Đa Vũ Trụ của riêng bạn! 🚀🌟", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryCoral),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lưu Kịch Bản", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

// Highly stylized script generator logic matching every combination
fun generateScenarioText(dramaTitle: String, eraId: String, twistId: String): String {
    val eraStr = when (eraId) {
        "cyberpunk" -> "Cyberpunk 3050"
        "prehistoric" -> "Tiền Sử Khủng Long"
        "fantasy" -> "Fantasy Phép Thuật"
        "zombie" -> "Zombie Hậu Tận Thế"
        else -> "Cổ Đại Tam Quốc"
    }

    val baseStory = when (dramaTitle) {
        "Vua Bài Tái Sinh(Phiên bản lồng tiếng)" -> {
            when (eraId) {
                "cyberpunk" -> "Thần Bài tái sinh dưới dạng một siêu AI sinh học với chip lượng tử thần tốc cấy sau gáy tại sòng bạc ảo Neo-Saigon. Anh ta có nhiệm vụ đánh bại tập đoàn tài phiệt thống trị nguồn năng lượng vũ trụ."
                "prehistoric" -> "Thần Bài xuyên không về bộ lạc Jura cổ đại, sử dụng các tấm đá chạm khắc hình khủng long bạo chúa làm bài vị. Anh đặt cược lãnh thổ săn bắn Raptor bằng cách lắc xương khủng long đoán số."
                "fantasy" -> "Thần Bài lúc này là đệ tử mật của Hội Pháp Sư Tối Cao, dùng các quân bài bài Tarot ma thuật triệu hồi rồng lửa và lốc xoáy để đấu trí tay đôi với Phù Thủy Hắc Ám tại Thung Lũng Rồng."
                "zombie" -> "Trận chiến sinh tử kịch tính tại thành trì người sống sót cuối cùng. Thần Bài thách đấu canh bạc 'Thấu Cám' với Vua Zombie khổng lồ đột biến; nếu thua, sòng bạc lượng tử sụp đổ và nhân loại diệt vong."
                else -> "Thần bài cầm quạt giấy ngọc bích xuyên không về thời Tam Quốc cát cứ. Anh ta lập tức biến các thẻ tre thành quân bài xì tố để đấu trí quyết định vận mệnh trận Xích Bích với Gia Cát Lượng."
            }
        }
        "Xe Tải Của Tôi Nghiền Nát Mọi Thứ" -> {
            when (eraId) {
                "cyberpunk" -> "Chiếc xe tải 18 bánh huyền thoại được bọc thép nano, lắp pháo xung điện ion siêu cấp và phản lực đẩy hạt nhân. Nó gầm rú nghiền nát tất cả các trạm kiểm soát tuần tiễu cơ giới của thế lực Android tàn ác."
                "prehistoric" -> "Xe tải khổng lồ chạy bằng năng lượng thô thô sơ chế tạo từ đá núi lửa và dầu thỏ. Nó càn quét, tông thẳng húc đổ những rào chắn khổng lồ và đối đầu trực tiếp với bầy voi ma mút điên cuồng phá phách."
                "fantasy" -> "Xe tải lúc này là 'Thần Khí Ma Pháp' bọc tinh thể kim cương và bay vút trên chổi ma thuật khổng lồ, cán dẹp tất cả các bức tường phòng ngự chứa đầy bẫy lửa của thế lực Vua Pháp Sư Bóng Tối."
                "zombie" -> "Xe tải trang bị cưa máy xoay phản lực khổng lồ bọc quanh thân, càn quét nghiền nát hàng triệu tầng lớp thây ma biến dị cuồng loạn trên quốc lộ tử thần để đưa vắc-xin cứu rỗi duy nhất về căn cứ."
                else -> "Xe tải xuất hiện thần sầu tại trung tâm sa trường Quan Độ thời Tam Quốc. Trở thành Thần Khí vô tiền khoáng hậu, húc văng vạn quân binh và phá nát hoàn toàn cổng thành kiên cố của Viên Thiệu chỉ trong nháy mắt."
            }
        }
        "Chiến Long Lệnh(Phiên bản lồng tiếng)" -> {
            when (eraId) {
                "cyberpunk" -> "Lệnh bài Chiến Long được tái thiết kế thành chìa khóa mật mã lượng tử mở khóa siêu robot chiến đấu tinh nhuệ hủy diệt. Nhân vật chính triệu hồi chiến long điện tử vây hãm tổng hành dinh đế chế robot."
                "prehistoric" -> "Chiến Long Lệnh là một chiếc ngà hóa thạch của Long Thần tối cổ. Khi giơ cao, nó điều khiển vạn thú và bầy khủng long ăn thịt Raptor rầm rập xông pha chiến trường dẹp loạn bộ lạc đối địch."
                "fantasy" -> "Chiến Long Lệnh giải ấn khế ước cổ xưa với Thần Long Băng Giá khổng lồ. Nam chính đứng trên đỉnh núi tuyết niệm chú triệu hồi bảo bão vĩnh hằng đóng băng toàn bộ lâu đài của hắc ma vương."
                "zombie" -> "Chiến Long Lệnh chính là vắc-xin cơ học tối tân tự động kích hoạt sóng não răn đe bầy zombie. Bất cứ thây ma nào bước vào vùng ảnh hưởng đều lập tức bị hóa giải độc tố bạo lực."
                else -> "Lệnh bài hoàng kim uy vũ ép Lưu Bị và Tào Tháo phải cùng ngồi lại hòa giải. Sức mạnh vương giả tỏa ra khiến hàng vạn binh sĩ sụp quỳ quy phục, thống nhất giang sơn về một mối."
            }
        }
        else -> {
            // General customized default template for other dramas
            when (eraId) {
                "cyberpunk" -> "Cốt truyện của tác phẩm '$dramaTitle' bỗng chốc rẽ sang thế giới $eraStr rực rỡ neon. Các nhân vật chuyển từ đấu trí sang dùng vũ khí năng lượng photon, giằng xé nội tâm sâu sắc giữa phần người và máy móc nano ảo diệu."
                "prehistoric" -> "Trong thế giới hoang sơ $eraStr, các nhân vật trong '$dramaTitle' phải mặc trang phục da hổ gầm rú, dùng rìu đá để phân định ranh giới bộ tộc và thuần hóa những loài dã thú khổng lồ khát máu."
                "fantasy" -> "Bối cảnh ma pháp ảo diệu của $eraStr phủ lên '$dramaTitle'. Các mâu thuẫn gia đình và tình yêu biến thành các trận đấu đũa phép ma thuật hoành tráng nổ tung trời xanh."
                "zombie" -> "Thế giới hoang tàn rợn người của $eraStr đặt các nhân vật vào bài kiểm tra sinh tồn nghiệt ngã. Họ phải cùng nhau đoàn kết cố thủ, chia nhau từng mẩu bánh mì khô và chiến đấu chống lại bầy thây ma biến dị."
                else -> "Các nhân vật xuyên không về thời Tam Quốc của $eraStr. Họ trở thành các mưu sĩ quân sư đại tài, mặc y phục cổ trang thướt tha đấu trí lập trận trên sa bàn quân sự kịch tính."
            }
        }
    }

    val twistStr = when (twistId) {
        "villain" -> "BƯỚC NGOẶT CHẤN ĐỘNG: Hoá ra nhân vật chính lại là BOSS CUỐI PHẢN DIỆN! Hóa ra mọi hy sinh cứu thế bấy lâu nay đều là màn kịch được sắp đặt sẵn để thâu tóm hoàn toàn nguồn lõi năng lượng vũ trụ thời đại này."
        "astronaut" -> "BIẾN SỐ BẤT NGỜ: Một Phi Hành Gia du hành thời gian từ thế kỷ 50 bỗng đáp tàu khẩn cấp xuống giữa chiến trường. Với chiếc súng laser bắn bong bóng xà phòng lượng tử, anh ta dọn sạch mọi nguy hiểm và biến kẻ địch thành thú bông cực cute."
        "cat_dream" -> "CÚ TWIST SIÊU BỰA: Khi xung đột đang lên tới đỉnh điểm nghẹt thở... BÙM! Toàn bộ thế giới nứt vỡ. Hoá ra toàn bộ câu chuyện hào hùng vượt thời không này chỉ là giấc mơ lúc ngủ trưa của chú mèo mập 'Hoàng Thượng'. Nó vừa tỉnh dậy gầm gừ cào cửa đòi sen cho ăn hạt."
        else -> "TÌNH TIẾT ĐẮT GIÁ: Mối tình tay năm kịch tính chưa từng có trong lịch sử nổ ra! Năm nhân vật chính yêu chéo nhau tạo thành một ngôi sao năm cánh ma thuật lượng tử, kích hoạt sức mạnh tối thượng cứu rỗi thời không khỏi thảm họa diệt vong."
    }

    return "◆ TẬP CHUYỂN THỂ: VŨ TRỤ THỜI KHÔNG ĐẶC BIỆT ◆\n\n" +
            "bối cảnh: Thế giới chuyển dịch sang không gian '$eraStr' với các quy luật vật lý và văn hóa biến chuyển hoàn toàn.\n\n" +
            "KỊCH BẢN CHI TIẾT:\n" +
            "--------------------------------------------------\n" +
            "[CẢNH 1: Khởi nguồn thời không mới]\n" +
            "Ánh sáng lượng tử bừng sáng chói lòa lấn át tầm nhìn. $baseStory Các nhân vật ngơ ngác nhìn nhau khi phát hiện cơ thể và trang phục của họ bỗng biến hóa kỳ lạ để thích nghi với môi trường mới.\n\n" +
            "[CẢNH 2: Xung đột dâng trào]\n" +
            "Sức ép từ thời không mới đè nặng lên mâu thuẫn gốc. Những cuộc tranh đoạt quyền lực, tình yêu, thù hận bùng nổ hoành tráng, kèm theo âm hưởng hùng tráng đặc trưng của thời đại này.\n\n" +
            "[CẢNH 3: Biến cố xoay chuyển càn khôn]\n" +
            "$twistStr Kẻ địch ngơ ngác, đồng minh ngỡ ngàng, cả vũ trụ dường như đảo điên trước biến cố điên rồ này!\n\n" +
            "--------------------------------------------------\n" +
            "◆ KẾT THÚC CHƯƠNG ĐA VŨ TRỤ ◆\n" +
            "(Kịch bản đã được mã hóa và lưu trữ an toàn vào chip lượng tử của tài khoản bạn)."
}

data class EraOption(val id: String, val name: String, val emoji: String, val themeColor: Color, val desc: String)
data class TwistOption(val id: String, val title: String, val desc: String)
