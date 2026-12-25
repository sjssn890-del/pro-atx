package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ConversationMessage
import com.example.data.model.ConversationStatus
import com.example.data.model.CustomerConversation
import com.example.data.repository.formatRelativeTimeAr
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianVoid
import kotlinx.coroutines.flow.Flow

@Composable
fun ConversationsScreen(
    conversations: List<CustomerConversation>,
    initialFilter: Int = 0, // 0 = all, 1 = handoff, 2 = muted
    isSendingReply: Boolean,
    observeMessages: (String) -> Flow<List<ConversationMessage>>,
    onSendOwnerReply: (CustomerConversation, String, () -> Unit) -> Unit,
    onApproveDraft: (CustomerConversation, String, () -> Unit) -> Unit,
    onDiscardDraft: (CustomerConversation) -> Unit,
    onUpdateStatus: (CustomerConversation, ConversationStatus, Boolean) -> Unit,
    onGoToChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable(initialFilter) { mutableIntStateOf(initialFilter) }
    var activeConversationId by rememberSaveable { mutableStateOf<String?>(null) }

    val activeConversation = conversations.firstOrNull { it.id == activeConversationId }

    if (activeConversation != null) {
        BackHandler { activeConversationId = null }
        ConversationThreadView(
            conversation = activeConversation,
            isSending = isSendingReply,
            messagesFlow = remember(activeConversation.id) { observeMessages(activeConversation.id) },
            onBack = { activeConversationId = null },
            onSendOwnerReply = { text, clear -> onSendOwnerReply(activeConversation, text, clear) },
            onApproveDraft = { text, clear -> onApproveDraft(activeConversation, text, clear) },
            onDiscardDraft = { onDiscardDraft(activeConversation) },
            onUpdateStatus = { status, paused -> onUpdateStatus(activeConversation, status, paused) },
            modifier = modifier
        )
        return
    }

    val filtered = remember(conversations, searchQuery, selectedFilter) {
        conversations.filter { conv ->
            val matchesFilter = when (selectedFilter) {
                1 -> conv.parsedStatus == ConversationStatus.HANDOFF
                2 -> conv.parsedStatus == ConversationStatus.MUTED
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                conv.customerName.lowercase().contains(q) ||
                conv.customerHandle.lowercase().contains(q) ||
                conv.telegramChatId.toString().contains(q) ||
                conv.lastMessage.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val handoffCount = conversations.count { it.parsedStatus == ConversationStatus.HANDOFF }
    val mutedCount = conversations.count { it.parsedStatus == ConversationStatus.MUTED }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(
                title = "المحادثات",
                subtitle = "كل رسائل الزباين من القنوات المربوطة في مكان واحد.",
                icon = Icons.Rounded.Forum
            )

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("اسم الزبون، @اليوزر أو رقم المحادثة") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conversations_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FoxGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )

            // Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPill(
                    label = "الكل (${conversations.size})",
                    selected = selectedFilter == 0,
                    onClick = { selectedFilter = 0 },
                    modifier = Modifier.weight(1f)
                )
                FilterPill(
                    label = "محوّلة ($handoffCount)",
                    selected = selectedFilter == 1,
                    onClick = { selectedFilter = 1 },
                    modifier = Modifier.weight(1f)
                )
                FilterPill(
                    label = "مكتومة ($mutedCount)",
                    selected = selectedFilter == 2,
                    onClick = { selectedFilter = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            if (filtered.isEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(contentPadding = PaddingValues(28.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (conversations.isEmpty()) "ما في محادثات هون" else "لا توجد محادثات مطابقة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (conversations.isEmpty()) {
                                "أول ما يحكي زبون مع حسابك المربوط، بتطلع محادثته هون وبتقدر ترد منها."
                            } else {
                                "جرّب تغيير كلمة البحث أو الفلتر."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (conversations.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            GoldGradientButton(
                                text = "اربط قناتك",
                                icon = Icons.AutoMirrored.Rounded.Send,
                                onClick = onGoToChannels,
                                testTag = "empty_chats_connect_button",
                                modifier = Modifier.widthIn(max = 220.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filtered, key = { it.id }) { conv ->
                        ConversationRowCard(
                            conversation = conv,
                            onClick = { activeConversationId = conv.id }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    conversation: CustomerConversation,
    onClick: () -> Unit
) {
    val isHandoff = conversation.parsedStatus == ConversationStatus.HANDOFF
    val isMuted = conversation.parsedStatus == ConversationStatus.MUTED

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            when {
                isHandoff -> FoxRose.copy(alpha = 0.5f)
                conversation.hasPendingDraft -> FoxViolet.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(FoxVioletContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = conversation.customerName.firstOrNull()?.toString() ?: "ز",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = FoxLavender
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.customerName.ifBlank { "زبون تلجرام" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatRelativeTimeAr(conversation.lastMessageAtMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = conversation.lastMessage.ifBlank { "لا توجد رسائل بعد" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isHandoff) MiniTag("محوّلة", FoxRose)
                    if (conversation.hasPendingDraft) MiniTag("مسودة جاهزة", FoxViolet)
                    if (isMuted) MiniTag("مكتومة", Color(0xFF64748B))
                    if (conversation.botPausedForChat) MiniTag("رد يدوي", FoxAmber)
                }
            }

            if (conversation.unreadCount > 0L) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(FoxGold),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = conversation.unreadCount.coerceAtMost(99L).toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianVoid
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationThreadView(
    conversation: CustomerConversation,
    isSending: Boolean,
    messagesFlow: Flow<List<ConversationMessage>>,
    onBack: () -> Unit,
    onSendOwnerReply: (String, () -> Unit) -> Unit,
    onApproveDraft: (String, () -> Unit) -> Unit,
    onDiscardDraft: () -> Unit,
    onUpdateStatus: (ConversationStatus, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var replyText by rememberSaveable { mutableStateOf("") }
    var draftEditorText by rememberSaveable(conversation.pendingDraftText) {
        mutableStateOf(conversation.pendingDraftText)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Thread Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "العودة للمحادثات",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.customerName.ifBlank { "زبون" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (conversation.botPausedForChat) "البوت موقّف بهذه المحادثة" else "البوت يتابع هذه المحادثة",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (conversation.botPausedForChat) FoxAmber else FoxEmerald
                        )
                    }
                    // Toggle bot pause for this chat
                    IconButton(
                        onClick = {
                            onUpdateStatus(conversation.parsedStatus, !conversation.botPausedForChat)
                        }
                    ) {
                        Icon(
                            imageVector = if (conversation.botPausedForChat) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                            contentDescription = if (conversation.botPausedForChat) "تفعيل البوت" else "إيقاف البوت للمحادثة",
                            tint = if (conversation.botPausedForChat) FoxEmerald else FoxAmber
                        )
                    }
                    // Toggle handoff
                    IconButton(
                        onClick = {
                            val next = if (conversation.parsedStatus == ConversationStatus.HANDOFF) ConversationStatus.OPEN else ConversationStatus.HANDOFF
                            onUpdateStatus(next, conversation.botPausedForChat)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "تحويل المحادثة",
                            tint = if (conversation.parsedStatus == ConversationStatus.HANDOFF) FoxRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Toggle mute
                    IconButton(
                        onClick = {
                            val next = if (conversation.parsedStatus == ConversationStatus.MUTED) ConversationStatus.OPEN else ConversationStatus.MUTED
                            onUpdateStatus(next, conversation.botPausedForChat)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "كتم المحادثة",
                            tint = if (conversation.parsedStatus == ConversationStatus.MUTED) FoxGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (conversation.parsedStatus == ConversationStatus.HANDOFF && conversation.handoffReason.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = FoxRose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "سبب التحويل: ${conversation.handoffReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FoxRose,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(messages, key = { it.id.ifBlank { "${it.sender}_${it.createdAtMs}" } }) { msg ->
                    val isCustomer = msg.sender == "customer"
                    val isOwner = msg.sender == "owner"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isCustomer) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 310.dp),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (!isCustomer) 4.dp else 16.dp,
                                bottomEnd = if (isCustomer) 4.dp else 16.dp
                            ),
                            color = when {
                                isOwner -> FoxGold.copy(alpha = 0.22f)
                                isCustomer -> MaterialTheme.colorScheme.surfaceContainerHigh
                                else -> FoxVioletContainer.copy(alpha = if (LocalIsDarkTheme.current) 0.78f else 0.9f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isOwner -> FoxGold.copy(alpha = 0.55f)
                                    isCustomer -> MaterialTheme.colorScheme.outlineVariant
                                    else -> FoxViolet.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!isCustomer) {
                                        Icon(
                                            imageVector = if (isOwner) Icons.Rounded.SupportAgent else Icons.Rounded.SmartToy,
                                            contentDescription = null,
                                            tint = if (isOwner) FoxGold else FoxLavender,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isOwner -> "أنت (صاحب المتجر)"
                                            isCustomer -> conversation.customerName.ifBlank { "الزبون" }
                                            else -> "رد البوت"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            isOwner -> FoxGold
                                            isCustomer -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> FoxLavender
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Pending Draft Approval Card
            if (conversation.hasPendingDraft) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = FoxVioletContainer.copy(alpha = if (LocalIsDarkTheme.current) 0.55f else 0.78f),
                    border = BorderStroke(1.2.dp, FoxViolet.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "مسودة البوت بانتظار موافقتك",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = FoxGoldBright
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftEditorText,
                            onValueChange = { draftEditorText = it },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDiscardDraft,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                            ) {
                                Text("تجاهل")
                            }
                            OutlinedButton(
                                onClick = { onApproveDraft(draftEditorText) {} },
                                enabled = !isSending && draftEditorText.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = FoxGold,
                                    contentColor = ObsidianVoid
                                ),
                                border = null
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("موافقة وإرسال", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Manual Owner Reply Bar
            Text(
                text = "عند إرسال ردك يدوياً سيتوقف البوت تلقائياً بهذه المحادثة.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { if (it.length <= 2000) replyText = it },
                    placeholder = { Text("اكتب ردّك بنفسك للزبون...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(enabled = replyText.isNotBlank() && !isSending) {
                            val t = replyText
                            replyText = ""
                            onSendOwnerReply(t) {}
                        },
                    shape = CircleShape,
                    color = FoxGold
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianVoid,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "إرسال الرد اليدوي",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            if (isDark) Color.White else FoxGold
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                ),
                color = if (selected) ObsidianVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniTag(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
