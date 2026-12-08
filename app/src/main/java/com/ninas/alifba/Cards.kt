package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CardsScreen(deck: Int, open: (Int) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(DECKS[deck].items) { i, it ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).clickable { open(i) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(it.emoji, fontSize = 40.sp)
                Text(it.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
        }
    }
}

@Composable
fun CardScreen(deck: Int, i: Int, say: (String) -> Unit, win: () -> Unit, done: () -> Unit) {
    val c = DECKS[deck].items[i]
    LaunchedEffect(deck, i) { say(itemSpeech(c)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.emoji, Modifier.padding(vertical = 16.dp), fontSize = 100.sp)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(3.dp, Color(0xFF7CC6A4), RoundedCornerShape(28.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            Text(c.text, Modifier.padding(top = 8.dp), fontSize = 24.sp, lineHeight = 40.sp, color = Plum, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(listenLabel()) { say(itemSpeech(c)) }
            Pill("⭐ فَهِمْت", Rose) { win(); say(praise()); done() }
        }
    }
}
