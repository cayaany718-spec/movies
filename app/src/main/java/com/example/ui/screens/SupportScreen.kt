package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.SupportTicketEntity
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ui.theme.*
import com.example.viewmodel.DramaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    viewModel: DramaViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val currentUserProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0: Chat AI, 1: Gửi Yêu Cầu, 2: Lịch Sử, 3: FAQ

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "TRUNG TÂM HỖ TRỢ",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F0F11)
                )
            )
        },
        containerColor = Color(0xFF0F0F11),
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Horizontal scrollable premium navigation tab-bar
            ScrollableTabRow(
                selectedTabIndex = activeTab,
                containerColor = Color(0xFF16161A),
                edgePadding = 12.dp,
                divider = { HorizontalDivider(color = BorderColor) },
                indicator = { tabPositions ->
                    if (activeTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = PrimaryCoral
                        )
                    }
                }
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Trợ Lý AI", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    selectedContentColor = PrimaryCoral,
                    unselectedContentColor = Color.Gray
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Gửi Yêu Cầu", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    selectedContentColor = PrimaryCoral,
                    unselectedContentColor = Color.Gray
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (tickets.isNotEmpty()) "Lịch Sử (${tickets.size})" else "Lịch Sử",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    selectedContentColor = PrimaryCoral,
                    unselectedContentColor = Color.Gray
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Câu Hỏi FAQ", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    selectedContentColor = PrimaryCoral,
                    unselectedContentColor = Color.Gray
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> ChatAiTab(viewModel = viewModel)
                    1 -> SubmitTicketTab(
                        viewModel = viewModel,
                        userEmail = currentUserProfile?.phoneNumber ?: "",
                        onTicketSubmitted = {
                            activeTab = 2 // Switch to History tab upon success
                        }
                    )
                    2 -> TicketHistoryTab(
                        tickets = tickets,
                        onDeleteTicket = { viewModel.deleteSupportTicket(it) }
                    )
                    3 -> FaqTab()
                }
            }
        }
    }
}

// ======================== TAB 0: CHAT AI ASSISTANT ========================

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Composable
fun ChatAiTab(viewModel: DramaViewModel) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    
    val chatMessages = remember {
        mutableStateListOf(
            ChatMessage("Xin chào! Mình là Trợ lý Chăm sóc Khách hàng AI của MovieBox đây 🦊🍿. Bạn có gặp khó khăn gì trong quá trình nạp xu, xem phim hay sử dụng Cổng đa vũ trụ AI không? Hãy chia sẻ để mình hỗ trợ ngay nhé!", false)
        )
    }
    
    var userText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F11))
    ) {
        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
        ) {
            items(chatMessages) { msg ->
                ChatBubble(message = msg)
            }
            if (isThinking) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                                .background(Color(0xFF1E1E24))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Trợ lý đang gõ", fontSize = 13.sp, color = Color.Gray)
                                LoadingDots()
                            }
                        }
                    }
                }
            }
        }

        // Input Area
        Surface(
            color = Color(0xFF16161A),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = userText,
                    onValueChange = { userText = it },
                    placeholder = { Text("Nhập câu hỏi của bạn...", fontSize = 13.sp, color = Color.Gray) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryCoral,
                        unfocusedBorderColor = BorderColor,
                        focusedContainerColor = Color(0xFF1F1F24),
                        unfocusedContainerColor = Color(0xFF1F1F24)
                    ),
                    shape = RoundedCornerShape(20.dp)
                )

                IconButton(
                    onClick = {
                        if (userText.trim().isNotBlank() && !isThinking) {
                            val prompt = userText.trim()
                            chatMessages.add(ChatMessage(prompt, true))
                            userText = ""
                            isThinking = true
                            
                            // Scroll to bottom
                            coroutineScope.launch {
                                listState.animateScrollToItem(chatMessages.size - 1)
                            }
                            
                            coroutineScope.launch {
                                val reply = viewModel.askAiSupport(prompt)
                                isThinking = false
                                chatMessages.add(ChatMessage(reply, false))
                                delayAndScroll(chatMessages.size - 1, listState)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (userText.isNotBlank()) PrimaryCoral else Color.Gray.copy(alpha = 0.3f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Gửi",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private suspend fun delayAndScroll(index: Int, state: androidx.compose.foundation.lazy.LazyListState) {
    kotlinx.coroutines.delay(100)
    state.animateScrollToItem(index)
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (message.isUser) PrimaryCoral else Color(0xFF1E1E24)
    val textColor = Color.White
    val shape = if (message.isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 0.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlignment
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            if (!message.isUser) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(colors = listOf(PrimaryGold, Color(0xFF8E24AA))))
                        .padding(bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🦊", fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(bubbleColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.text,
                    color = textColor,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun LoadingDots() {
    var step by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            step = (step + 1) % 4
            kotlinx.coroutines.delay(350)
        }
    }
    Text(
        text = ".".repeat(step),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White
    )
}

// ======================== TAB 1: GỬI YÊU CẦU HỖ TRỢ ========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitTicketTab(
    viewModel: DramaViewModel,
    userEmail: String,
    onTicketSubmitted: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf("Giao dịch / Nạp xu 💰") }
    var emailInput by remember { mutableStateOf(userEmail.ifBlank { "" }) }
    var descriptionInput by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    
    var isExpanded by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val categories = listOf(
        "Giao dịch / Nạp xu 💰",
        "Lỗi phát video 🎬",
        "Góp ý tính năng 🌀",
        "Tài khoản / Bảo mật 🔐",
        "Lỗi khác 🛠️"
    )

    // Image Picker Launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        attachedImageUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F11))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "GỬI YÊU CẦU HỖ TRỢ KỸ THUẬT",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Yêu cầu của quý khách sẽ được gửi tới bộ phận kỹ thuật 24/7 và phản hồi tự động lập tức bởi AI kết hợp người thật.",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        // Category dropdown menu
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Chọn Nhóm Vấn Đề", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                
                ExposedDropdownMenuBox(
                    expanded = isExpanded,
                    onExpandedChange = { isExpanded = !isExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryCoral,
                            unfocusedBorderColor = BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF16161A),
                            unfocusedContainerColor = Color(0xFF16161A)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = isExpanded,
                        onDismissRequest = { isExpanded = false },
                        modifier = Modifier.background(Color(0xFF1E1E24))
                    ) {
                        categories.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption, color = Color.White, fontSize = 13.sp) },
                                onClick = {
                                    selectedCategory = selectionOption
                                    isExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Contact Email
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Email Liên Hệ", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    placeholder = { Text("Nhập email nhận phản hồi", color = Color.Gray, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryCoral,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF16161A),
                        unfocusedContainerColor = Color(0xFF16161A)
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }

        // Problem Description
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Mô Tả Chi Tiết Vấn Đề", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = descriptionInput,
                    onValueChange = { descriptionInput = it },
                    placeholder = { Text("Quý khách vui lòng mô tả chi tiết lỗi gặp phải hoặc ý kiến góp ý... (Tối thiểu 10 ký tự)", color = Color.Gray, fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryCoral,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF16161A),
                        unfocusedContainerColor = Color(0xFF16161A)
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }

        // Real Screenshot upload preview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ảnh Chụp Màn Hình (Nếu có)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E24)),
                        border = BorderStroke(1.dp, BorderColor),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = PrimaryGold, modifier = Modifier.size(18.dp))
                            Text("Chọn Ảnh Minh Họa", color = Color.White, fontSize = 12.sp)
                        }
                    }

                    if (attachedImageUri != null) {
                        TextButton(
                            onClick = { attachedImageUri = null }
                        ) {
                            Text("Xóa Ảnh ❌", color = Color.Red, fontSize = 12.sp)
                        }
                    }
                }

                if (attachedImageUri != null) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                    ) {
                        AsyncImage(
                            model = attachedImageUri,
                            contentDescription = "Screenshot attached",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    }
                }
            }
        }

        // Submit Button
        item {
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = {
                    if (emailInput.isBlank()) {
                        Toast.makeText(context, "Vui lòng cung cấp email liên hệ!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (descriptionInput.trim().length < 10) {
                        Toast.makeText(context, "Mô tả vấn đề quá ngắn (tối thiểu 10 ký tự)!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSubmitting = true
                    coroutineScope.launch {
                        viewModel.submitSupportTicket(
                            category = selectedCategory,
                            description = descriptionInput.trim(),
                            email = emailInput.trim(),
                            imageUri = attachedImageUri?.toString()
                        )
                        isSubmitting = false
                        Toast.makeText(context, "Gửi hỗ trợ thành công! Đã tạo Ticket hỗ trợ kỹ thuật thực tế.", Toast.LENGTH_LONG).show()
                        onTicketSubmitted()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryCoral),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                } else {
                    Text("Gửi Yêu Cầu Hỗ Trợ 🚀", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

// ======================== TAB 2: TICKET HISTORY & RESPONSE ========================

@Composable
fun TicketHistoryTab(
    tickets: List<SupportTicketEntity>,
    onDeleteTicket: (Int) -> Unit
) {
    if (tickets.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0F11)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ConfirmationNumber,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.5f),
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "Chưa Có Yêu Cầu Hỗ Trợ Nào",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Khi bạn gửi yêu cầu hỗ trợ lỗi hoặc nạp thẻ, danh sách ticket sẽ hiển thị kèm phản hồi tại đây.",
                    color = Color.Gray.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0F11))
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tickets) { ticket ->
                TicketItemCard(ticket = ticket, onDelete = { onDeleteTicket(ticket.id) })
            }
        }
    }
}

@Composable
fun TicketItemCard(
    ticket: SupportTicketEntity,
    onDelete: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    val statusColor = when (ticket.status) {
        "Đã phản hồi" -> Color(0xFF4CAF50)
        "Đang xử lý" -> Color(0xFFFF9800)
        else -> Color(0xFF2196F3)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF16161A)),
        border = BorderStroke(1.dp, if (isExpanded) PrimaryCoral.copy(alpha = 0.5f) else BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.category,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Gửi lúc: " + java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ticket.createdAt)),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                // Status tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .border(1.dp, statusColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = ticket.status,
                        fontSize = 10.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            
            Text(
                text = ticket.description,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            if (ticket.imageUri != null && isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Ảnh chụp màn hình đính kèm:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .height(180.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    AsyncImage(
                        model = ticket.imageUri,
                        contentDescription = "Attached image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = BorderColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (ticket.reply != null) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryCoral)
                                    .padding(bottom = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("👩‍💻", fontSize = 11.sp)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text("Đội Ngũ Phản Hồi MovieBox:", fontSize = 12.sp, color = PrimaryGold, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ticket.reply,
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = PrimaryCoral, strokeWidth = 2.dp)
                            Text(
                                text = "Đang xử lý phân loại, phản hồi tự động sẽ xuất hiện sau vài giây...",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.1f)),
                        border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.End),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Xóa Ticket này", color = Color.Red, fontSize = 11.sp)
                    }
                }
            }

            if (!isExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand",
                        tint = Color.Gray.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ======================== TAB 3: FAQ ACCORDION ========================

@Composable
fun FaqTab() {
    val faqItems = listOf(
        FaqItem(
            question = "💰 Làm cách nào để nhận thêm Xu (Coins) miễn phí?",
            answer = "MovieBox cung cấp rất nhiều cơ hội tích lũy xu thực tế hàng ngày:\n- Điểm danh hằng ngày tại mục cá nhân (Nhận tới 50 Xu).\n- Đăng ký và liên kết tài khoản Google để nhận ngay 100 Xu quà khởi nghiệp.\n- Tham gia Vòng Quay May Mắn (Lucky Spin) nhận miễn phí thêm hàng trăm xu mỗi ngày."
        ),
        FaqItem(
            question = "🎬 Tại sao tôi cần nạp xu để xem phim?",
            answer = "Mỗi bộ phim ngắn trên MovieBox được sản xuất với tiêu chuẩn điện ảnh chuyên nghiệp. Tập 1 luôn miễn phí 100%. Các tập sau yêu cầu mở khóa bằng xu nhằm hỗ trợ chi phí cho các nhà sáng tạo phim và biên kịch tiếp tục ra mắt thêm phim mới chất lượng cao."
        ),
        FaqItem(
            question = "🌀 Cổng đa vũ trụ AI (AI Multiverse) hoạt động như thế nào?",
            answer = "Đây là tính năng độc quyền của MovieBox tích hợp công nghệ AI Gemini 3.5 Flash thực tế. Khi quý khách chọn bộ phim yêu thích, kỷ nguyên mong muốn (như Cyberpunk, Kỷ Jura, Phép thuật) và một cú 'twist' cốt truyện, hệ thống AI sẽ tự động phân tích và tạo kịch bản chuyển thể thời không độc đáo mang đậm dấu ấn riêng của quý khách chỉ sau vài giây."
        ),
        FaqItem(
            question = "💳 Tôi đã thanh toán nạp xu nhưng chưa nhận được xu?",
            answer = "Do đồng bộ mạng hoặc cổng Firebase đôi lúc có độ trễ ngắn (tối đa 1-2 phút). Quý khách vui lòng thử tải lại trang hoặc tắt đi bật lại app. Nếu vẫn chưa thấy xu, hãy truy cập tab 'Gửi Yêu Cầu' ngay bên cạnh, mô tả ngắn kèm mã hóa hóa đơn, bộ phận chăm sóc khách hàng AI sẽ đối soát và cộng xu bù ngay tức thì!"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F11))
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "CÂU HỎI THƯỜNG GẶP (FAQ)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Các hướng dẫn nhanh hỗ trợ giải quyết thắc mắc tức thời cho quý khách.",
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(faqItems) { faq ->
            FaqAccordionItem(faq = faq)
        }
    }
}

data class FaqItem(val question: String, val answer: String)

@Composable
fun FaqAccordionItem(faq: FaqItem) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF16161A)),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = faq.question,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = faq.answer,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}
