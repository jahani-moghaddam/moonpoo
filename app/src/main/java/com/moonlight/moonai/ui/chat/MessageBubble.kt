package com.moonlight.moonai.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonlight.moonai.data.Message
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography

@Composable
fun MessageBubble(
    message: Message,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (message.isUser) {
                        Modifier.widthIn(max = screenWidth * 0.8f)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .background(
                    color = if (message.isUser) {
                        Color.White.copy(alpha = 0.1f)
                    } else {
                        Color.Transparent
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(
                    start = if (message.isUser) 12.dp else 0.dp,
                    end = if (message.isUser) 12.dp else 0.dp,
                    top = 12.dp,
                    bottom = 12.dp
                )
        ) {
            if (message.isUser) {
                // User messages: plain text
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                    color = Color.White
                )
            } else {
                // AI messages: markdown rendering
                if (message.content.isNotEmpty()) {
                    // Clean up malformed markdown before rendering
                    val cleanedContent = message.content
                        .replace(Regex("^>+"), "")  // Remove leading > characters
                        .replace(Regex("\n>+"), "\n")  // Remove > at start of lines
                        .trim()
                    
                    if (cleanedContent.isNotEmpty()) {
                        Markdown(
                            content = cleanedContent,
                            modifier = Modifier.fillMaxWidth(),
                            typography = markdownTypography(
        paragraph = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp)
    )
                        )
                    }
                }
            }
        }
    }
}


