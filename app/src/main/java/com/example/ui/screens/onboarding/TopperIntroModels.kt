package com.example.ui.screens.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

data class TopperFeatureTile(
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val badgeTag: String? = null
)

data class TopperIntroChapter(
    val id: String,
    val chapterCode: String,
    val eyebrow: String,
    val headline: String,
    val gujaratiTagline: String,
    val subtitle: String,
    @DrawableRes val heroArtRes: Int,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val metricPills: List<String>,
    val features: List<TopperFeatureTile>,
    val nextChapterHint: String?
)

object TopperIntroCatalog {

    val ChampagneGold = Color(0xFFF5C76B)
    val WarmAmber = Color(0xFFD99B26)
    val ElectricSapphire = Color(0xFF60A5FA)
    val LuminousCyan = Color(0xFF22D3EE)
    val ScholarEmerald = Color(0xFF34D399)
    val RoyalViolet = Color(0xFFA78BFA)

    val chapters: List<TopperIntroChapter> = listOf(
        TopperIntroChapter(
            id = "genius_overview",
            chapterCode = "01",
            eyebrow = "THE 90+ GENIUS WORKSPACE",
            headline = "Engineered for Board Toppers",
            gujaratiTagline = "તમારી મહેનત, સ્માર્ટ સિસ્ટમ — 90+ બોર્ડ ટોપર બનવાની સંપૂર્ણ તૈયારી",
            subtitle = "Every core & newly crafted tool in NEXORA LEARN unified in one distraction-free Class 12 Commerce command center.",
            heroArtRes = R.drawable.img_intro_topper_crest,
            accentPrimary = ChampagneGold,
            accentSecondary = ElectricSapphire,
            metricPills = listOf("7 GSEB Subjects", "45/15 Focus", "AI + Live XP"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.Rounded.School,
                    title = "All 7 Commerce Subjects",
                    detail = "Accounts, Stat, Eco, OCM, SP & CC, English & Gujarati."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Dashboard,
                    title = "Home Quick Study Hub",
                    detail = "One-tap shortcut to AI Coach, Countdown & Challenges.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Palette,
                    title = "3 Synced Themes",
                    detail = "Light Focus, Deep Navy & Navy Night across all bars.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Permanent Vault",
                    detail = "Zero auto-delete local Room storage + phone backup."
                )
            ),
            nextChapterHint = "Syllabus & Roadmaps"
        ),
        TopperIntroChapter(
            id = "syllabus_mastery",
            chapterCode = "02",
            eyebrow = "SYLLABUS & EXAM STRATEGY",
            headline = "Master Every Chapter & Mark",
            gujaratiTagline = "દરેક પ્રકરણ અને ગુણ પર સંપૂર્ણ પકડ",
            subtitle = "Turn the entire Gujarat Board Class 12 Commerce syllabus into a clear, measurable path toward distinction.",
            heroArtRes = R.drawable.img_intro_topper_crest,
            accentPrimary = ScholarEmerald,
            accentSecondary = LuminousCyan,
            metricPills = listOf("Chapter Ticks", "90+ Calculator", "Roadmaps"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Chapter Mastery Tracker",
                    detail = "Check off completed textbook chapters & track live %."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Flag,
                    title = "Subject Milestones",
                    detail = "Break heavy chapters into achievable revision targets."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Calculate,
                    title = "90+ Marks Calculator",
                    detail = "Simulate subject marks and plan your exact board score."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Route,
                    title = "Exam Roadmaps",
                    detail = "Guided School Exam & GSEB Board timeline at a glance."
                )
            ),
            nextChapterHint = "Focus Timer & Planner"
        ),
        TopperIntroChapter(
            id = "deep_focus_planner",
            chapterCode = "03",
            eyebrow = "PRECISION FOCUS & PLANNER",
            headline = "Deep Focus Timer & Smart Alerts",
            gujaratiTagline = "ફોકસ ટાઈમર, ટુ-ડુ પ્લાનર અને સ્માર્ટ ફોન નોટિફિકેશન",
            subtitle = "Lock into peak scholar flow with 45/15 Pomodoro blocks, a floating timer bar, and timely real phone notifications.",
            heroArtRes = R.drawable.img_intro_ai_focus_hub,
            accentPrimary = ElectricSapphire,
            accentSecondary = LuminousCyan,
            metricPills = listOf("45m / 15m Timer", "To-Do Hub", "Phone Alerts"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.Rounded.Timer,
                    title = "45/15 & Open Focus",
                    detail = "Global floating timer bar keeps running across every tab."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "To-Do & Calendar View",
                    detail = "Organize daily tasks, deadlines & past study logs."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Smart Notifications",
                    detail = "Real Morning, Evening, Night & 7 PM pending task alerts.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Auto Session Logging",
                    detail = "Every finished study block logs hours & triggers XP."
                )
            ),
            nextChapterHint = "Study Hub & Nexora AI"
        ),
        TopperIntroChapter(
            id = "study_hub_ai",
            chapterCode = "04",
            eyebrow = "STUDY HUB · INTELLIGENCE SUITE",
            headline = "Nexora AI Coach & Weekly Missions",
            gujaratiTagline = "24/7 AI સ્ટડી કોચ, બોર્ડ કાઉન્ટડાઉન અને દૈનિક અભ્યાસ ટિપ્સ",
            subtitle = "Your dedicated Study Hub brings together AI mentorship, live board countdown, weekly bonus missions, and daily tips.",
            heroArtRes = R.drawable.img_intro_ai_focus_hub,
            accentPrimary = RoyalViolet,
            accentSecondary = ChampagneGold,
            metricPills = listOf("Nexora AI", "GSEB Countdown", "Weekly Bonus"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.Rounded.Psychology,
                    title = "Nexora AI Study Coach",
                    detail = "Ask Accounts, Statistics & Economics doubts anytime.",
                    badgeTag = "HUB"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.HourglassTop,
                    title = "Gujarat Board Countdown",
                    detail = "Live board exam days tracker right inside Study Hub.",
                    badgeTag = "HUB"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Bolt,
                    title = "Weekly Challenge",
                    detail = "Complete time-bound subject missions for bonus XP.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Lightbulb,
                    title = "દૈનિક અભ્યાસ ટિપ્સ",
                    detail = "Actionable daily study tips + Saved Tips library.",
                    badgeTag = "HUB"
                )
            ),
            nextChapterHint = "XP, Badges & Lottie"
        ),
        TopperIntroChapter(
            id = "gamification_lottie",
            chapterCode = "05",
            eyebrow = "GAMIFICATION & ANALYTICS",
            headline = "Live XP, 10 Levels & Lottie Rewards",
            gujaratiTagline = "લાઈવ XP પોપ-અપ, 10 લેવલ, બેજ અને Lottie સેલિબ્રેશન",
            subtitle = "Every genuine study hour rewards you instantly with floating XP pop-ups, animated Lottie celebrations, and deep analytics.",
            heroArtRes = R.drawable.img_intro_trophy_mastery,
            accentPrimary = ChampagneGold,
            accentSecondary = RoyalViolet,
            metricPills = listOf("Live +XP Pop-up", "10 Levels", "Lottie Bursts"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Floating XP Pop-up",
                    detail = "Instant animated +XP feedback when completing tasks.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Celebration,
                    title = "Lottie Celebrations",
                    detail = "Full-screen Lottie burst on every badge & level-up.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.MilitaryTech,
                    title = "10 Ranks & 10 Badges",
                    detail = "Beginner to Legend + Early Bird, Night Owl & Streaks.",
                    badgeTag = "NEW"
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.BarChart,
                    title = "365 Heatmap & Charts",
                    detail = "Weekly subject breakdown & daily consistency heatmap."
                )
            ),
            nextChapterHint = "Rankings & Safe Vault"
        ),
        TopperIntroChapter(
            id = "leaderboard_vault",
            chapterCode = "06",
            eyebrow = "COMMUNITY, THEMES & DATA SAFETY",
            headline = "Rank Globally. Save Permanently.",
            gujaratiTagline = "ગ્લોબલ લીડરબોર્ડ, ફ્રેન્ડ્સ અને કાયમી સુરક્ષિત ડેટા",
            subtitle = "Compete with real verified study hours, customize your dark or light theme, and back up your progress forever.",
            heroArtRes = R.drawable.img_intro_trophy_mastery,
            accentPrimary = ScholarEmerald,
            accentSecondary = ChampagneGold,
            metricPills = listOf("Verified Rank", "Cloud + Phone", "Zero Data Loss"),
            features = listOf(
                TopperFeatureTile(
                    icon = Icons.Rounded.Leaderboard,
                    title = "Global Leaderboard",
                    detail = "Verified study hours & XP rankings with top scholars."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.Groups,
                    title = "Friends & Study Chat",
                    detail = "Add classmates via Student ID & stay accountable."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = "Daily & Longest Streak",
                    detail = "Protect your streak across timezone-safe study days."
                ),
                TopperFeatureTile(
                    icon = Icons.Rounded.CloudDone,
                    title = "Cloud + Device Backup",
                    detail = "Google Sync + dedicated phone folder auto-backup."
                )
            ),
            nextChapterHint = null
        )
    )
}
