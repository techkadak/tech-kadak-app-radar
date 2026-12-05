package com.techkadak.appradar.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.techkadak.appradar.R
import com.techkadak.appradar.ui.components.FollowTechKadakDialog
import com.techkadak.appradar.ui.components.RadarCard
import kotlinx.coroutines.delay

/**
 * Premium TechKadak Splash Screen with replaceable Lottie intro animation slot.
 * Replace `app/src/main/assets/intro_animation_placeholder.json` with your custom Lottie JSON
 * to customize the intro without touching Kotlin code.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("intro_animation_placeholder.json"))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever
    )

    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "splashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(550),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1450)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF142A00), Color(0xFF050705), Color(0xFF000000))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = Modifier.size(290.dp)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
                .padding(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.techkadak_logo),
                contentDescription = "TechKadak",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .border(2.5.dp, Color(0xFF7CFF00), RoundedCornerShape(30.dp))
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "TechKadak",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            )
            Surface(
                color = Color(0xFF7CFF00),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "APP RADAR",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "DISCOVER. EXPLORE. UPDATE.",
                color = Color(0xFFA6B2A6),
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    followDismissed: Boolean,
    onDismissFollow: () -> Unit,
    onContinue: () -> Unit
) {
    var showFollowPopup by remember { mutableStateOf(!followDismissed) }
    val context = LocalContext.current

    if (showFollowPopup) {
        FollowTechKadakDialog(
            onDismiss = {
                showFollowPopup = false
                onDismissFollow()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.techkadak_mascot),
                contentDescription = "TechKadak Mascot",
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Welcome to TechKadak",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Next-Generation Android App Discovery",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(18.dp))

            val highlights = listOf(
                Triple(Icons.Rounded.AutoAwesome, "Daily 10 Verified Apps", "Fresh open-source & utility picks every day with full archive."),
                Triple(Icons.Rounded.VerifiedUser, "Official Sources Only", "Direct GitHub Releases, F-Droid & official sites — zero fake APKs."),
                Triple(Icons.Rounded.Palette, "7 Themes + Custom Studio", "Neon Lime default, AMOLED, Dark Glass, Light Premium & your own palette.")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                highlights.forEach { (icon, title, desc) ->
                    RadarCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("EXPLORE TECHKADAK", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.ArrowForward, contentDescription = null)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/techkadak/")))
                }) {
                    Text("Instagram @techkadak", style = MaterialTheme.typography.labelMedium)
                }
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com/@aakuop")))
                }) {
                    Text("YouTube @aakuop", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
