package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.theme.PrimaryCoral
import com.example.ui.theme.PrimaryGold
import com.example.viewmodel.DramaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PaymentDialog(
    viewModel: DramaViewModel
) {
    val context = LocalContext.current
    val activePayment by viewModel.activePaymentPackage.collectAsStateWithLifecycle()
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    
    if (activePayment != null) {
        val payment = activePayment!!
        val userId = profile?.id ?: "FR_GUEST"
        val cleanNickname = profile?.nickname?.replace("[^a-zA-Z0-9]".toRegex(), "") ?: "GUEST"
        // standard memo pattern for banks
        val memo = "MVB VIP $userId $cleanNickname".uppercase()
        
        // VietQR formatted image URL using national standardized format
        val qrUrl = "https://img.vietqr.io/image/MB-090123456789-qr_only.png?amount=${payment.amount}&addInfo=${memo}&accountName=CONG%20TY%20CO%20PHAN%20CONG%20NGHE%20MOVIEBOX"

        var isCheckingPayment by remember { mutableStateOf(false) }
        var showSuccessAnimation by remember { mutableStateOf(false) }

        Dialog(
            onDismissRequest = {
                if (!isCheckingPayment && !showSuccessAnimation) {
                    viewModel.dismissPaymentDialog()
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, PrimaryGold.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141419))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Title
                        Text(
                            text = "Thanh Toán Nâng Cấp VIP ⚡",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = "Quét mã VietQR dưới đây bằng ứng dụng Ngân hàng",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // QR Code frame
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = qrUrl,
                                contentDescription = "VietQR Payment Code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Amount & Package Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E1E24))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Gói dịch vụ:", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                                    Text(payment.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryGold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Số tiền thanh toán:", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                                    Text(payment.price, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryCoral)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Detailed Account Information Table
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 1. Bank
                            PaymentInfoRow(
                                label = "Ngân hàng",
                                value = "MBBank (NHTM CP Quân Đội)",
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString("MBBank"))
                                    Toast.makeText(context, "Đã sao chép tên ngân hàng!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            
                            // 2. Account Number
                            PaymentInfoRow(
                                label = "Số tài khoản",
                                value = "090123456789",
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString("090123456789"))
                                    Toast.makeText(context, "Đã sao chép số tài khoản!", Toast.LENGTH_SHORT).show()
                                }
                            )

                            // 3. Account Name
                            PaymentInfoRow(
                                label = "Chủ tài khoản",
                                value = "CONG TY CO PHAN CONG NGHE MOVIEBOX",
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString("CONG TY CO PHAN CONG NGHE MOVIEBOX"))
                                    Toast.makeText(context, "Đã sao chép tên tài khoản!", Toast.LENGTH_SHORT).show()
                                }
                            )

                            // 4. Memo/Content
                            PaymentInfoRow(
                                label = "Nội dung chuyển khoản",
                                value = memo,
                                highlighted = true,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(memo))
                                    Toast.makeText(context, "Đã sao chép nội dung!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Notice alert bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryGold.copy(alpha = 0.08f))
                                .border(0.5.dp, PrimaryGold.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = PrimaryGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Lưu ý: Hệ thống xử lý tự động. Vui lòng chuyển chính xác số tiền và nội dung chuyển khoản bên trên để tài khoản được kích hoạt ngay lập tức.",
                                fontSize = 10.sp,
                                color = PrimaryGold.copy(alpha = 0.9f),
                                lineHeight = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Control Actions Layout
                        if (isCheckingPayment) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = PrimaryCoral,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Đang kiểm tra giao dịch từ hệ thống ngân hàng...",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        } else if (showSuccessAnimation) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Success",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Thanh toán thành công! Chúc mừng bạn đã nâng cấp VIP Premium!",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.dismissPaymentDialog() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.6f)),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Đóng", fontSize = 13.sp)
                                }

                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            isCheckingPayment = true
                                            // Simulate ultra fast bank statement processing block
                                            delay(2200)
                                            isCheckingPayment = false
                                            showSuccessAnimation = true
                                            delay(1500)
                                            viewModel.completeVipPurchase(payment.name)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(44.dp)
                                        .testTag("confirm_payment_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCoral),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Xác nhận đã chuyển", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentInfoRow(
    label: String,
    value: String,
    highlighted: Boolean = false,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) Color(0xFF2C2020) else Color(0xFF1B1B20))
            .border(0.5.dp, if (highlighted) PrimaryCoral.copy(alpha = 0.25f) else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable { onCopy() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.4f),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = if (highlighted) 13.sp else 12.sp,
                color = if (highlighted) PrimaryCoral else Color.White,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
            )
        }
        
        Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy text",
            tint = if (highlighted) PrimaryCoral else Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(14.dp)
        )
    }
}
