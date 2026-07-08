#!/usr/bin/env python3
"""Generate Ramakoti Technical Documentation PDF for management review."""

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT, TA_JUSTIFY
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import cm, mm
from reportlab.platypus import (
    HRFlowable,
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)
from reportlab.graphics.shapes import Drawing, Rect, String, Line, Polygon
from reportlab.graphics import renderPDF
from reportlab.platypus import Flowable
from datetime import datetime

OUTPUT = "/Users/apple/Desktop/Ram_koti_count/docs/Ramakoti_Technical_Documentation.pdf"
PAGE_W, PAGE_H = A4

# Brand colors
SAFFRON = colors.HexColor("#E85D04")
GOLD = colors.HexColor("#FFB627")
DARK = colors.HexColor("#1F1207")
MUTED = colors.HexColor("#6D5A44")
LIGHT_BG = colors.HexColor("#FFF8EE")
ACCENT = colors.HexColor("#FF8C42")


class BoxDiagram(Flowable):
    """Simple layered architecture diagram."""

    def __init__(self, title, layers, width=16*cm, box_h=1.1*cm):
        Flowable.__init__(self)
        self.title = title
        self.layers = layers
        self.width = width
        self.box_h = box_h
        self.height = (len(layers) * (box_h + 0.35*cm)) + 1.2*cm

    def draw(self):
        c = self.canv
        c.setFont("Helvetica-Bold", 11)
        c.setFillColor(DARK)
        c.drawString(0, self.height - 14, self.title)
        y = self.height - 1.0*cm
        palette = [SAFFRON, GOLD, ACCENT, colors.HexColor("#BF4A00"), colors.HexColor("#8B5A00")]
        for i, (label, desc) in enumerate(self.layers):
            color = palette[i % len(palette)]
            c.setFillColor(color)
            c.roundRect(0, y - self.box_h, self.width, self.box_h, 6, fill=1, stroke=0)
            c.setFillColor(colors.white)
            c.setFont("Helvetica-Bold", 10)
            c.drawString(8, y - self.box_h/2 - 2, label)
            c.setFont("Helvetica", 8)
            c.drawString(8, y - self.box_h/2 - 14, desc)
            if i < len(self.layers) - 1:
                cx = self.width / 2
                c.setStrokeColor(MUTED)
                c.setLineWidth(1)
                c.line(cx, y - self.box_h - 2, cx, y - self.box_h - 0.32*cm)
                # arrow head
                c.line(cx, y - self.box_h - 0.32*cm, cx-4, y - self.box_h - 0.12*cm)
                c.line(cx, y - self.box_h - 0.32*cm, cx+4, y - self.box_h - 0.12*cm)
            y -= self.box_h + 0.35*cm


class ErdDiagram(Flowable):
    """Entity-relationship diagram for Room database."""

    def __init__(self, width=16*cm):
        Flowable.__init__(self)
        self.width = width
        self.height = 7*cm

    def draw(self):
        c = self.canv
        entities = [
            (0.5*cm, 4.8*cm, "sessions", [
                "id (PK)", "chant_id", "date", "count",
                "start_time_ms", "end_time_ms", "duration_ms"
            ]),
            (6*cm, 4.8*cm, "goals", [
                "id (PK)", "target", "chant_id (FK*)",
                "created_at_ms", "completed_at_ms"
            ]),
            (11.5*cm, 4.8*cm, "custom_chants", [
                "id (PK)", "display_name",
                "primary_phrase", "aliases"
            ]),
            (6*cm, 0.8*cm, "DataStore Prefs", [
                "theme, chant, haptics",
                "reminder, lenient_matching"
            ]),
        ]
        for x, y, name, fields in entities:
            h = 0.35*cm + len(fields)*0.32*cm
            c.setFillColor(colors.white)
            c.setStrokeColor(SAFFRON)
            c.setLineWidth(1.5)
            c.roundRect(x, y, 4.2*cm, h, 4, fill=1, stroke=1)
            c.setFillColor(SAFFRON)
            c.rect(x, y + h - 0.55*cm, 4.2*cm, 0.55*cm, fill=1, stroke=0)
            c.setFillColor(colors.white)
            c.setFont("Helvetica-Bold", 8)
            c.drawCentredString(x + 2.1*cm, y + h - 0.38*cm, name)
            c.setFillColor(DARK)
            c.setFont("Helvetica", 7)
            fy = y + h - 0.75*cm
            for f in fields:
                c.drawString(x + 0.15*cm, fy, f)
                fy -= 0.32*cm
        # Relationship lines
        c.setStrokeColor(MUTED)
        c.setLineWidth(0.8)
        c.setDash([3, 2])
        c.line(4.7*cm, 5.5*cm, 6*cm, 5.5*cm)
        c.line(10.2*cm, 5.5*cm, 11.5*cm, 5.5*cm)
        c.setDash([])
        c.setFont("Helvetica-Oblique", 7)
        c.setFillColor(MUTED)
        c.drawString(4.5*cm, 5.65*cm, "chant_id")
        c.drawString(10*cm, 5.65*cm, "custom_<id>")
        c.line(8.1*cm, 4.8*cm, 8.1*cm, 2.5*cm)
        c.drawString(8.3*cm, 3.5*cm, "selected_chant")


class FlowDiagram(Flowable):
    """Horizontal process flow diagram."""

    def __init__(self, steps, width=16*cm):
        Flowable.__init__(self)
        self.steps = steps
        self.width = width
        self.height = 2.2*cm

    def draw(self):
        c = self.canv
        n = len(self.steps)
        box_w = (self.width - (n-1)*0.4*cm) / n
        x = 0
        for i, step in enumerate(self.steps):
            c.setFillColor(LIGHT_BG)
            c.setStrokeColor(SAFFRON)
            c.setLineWidth(1.2)
            c.roundRect(x, 0.6*cm, box_w, 1.2*cm, 4, fill=1, stroke=1)
            c.setFillColor(DARK)
            c.setFont("Helvetica", 7.5)
            words = step.split()
            line1 = " ".join(words[:len(words)//2+1]) if len(words) > 2 else step
            line2 = " ".join(words[len(words)//2+1:]) if len(words) > 2 else ""
            c.drawCentredString(x + box_w/2, 1.35*cm, line1[:22])
            if line2:
                c.drawCentredString(x + box_w/2, 1.05*cm, line2[:22])
            if i < n - 1:
                c.setStrokeColor(SAFFRON)
                c.line(x + box_w + 2, 1.2*cm, x + box_w + 0.38*cm, 1.2*cm)
                c.line(x + box_w + 0.38*cm, 1.2*cm, x + box_w + 0.1*cm, 1.35*cm)
                c.line(x + box_w + 0.38*cm, 1.2*cm, x + box_w + 0.1*cm, 1.05*cm)
            x += box_w + 0.4*cm


def build_styles():
    styles = getSampleStyleSheet()
    styles.add(ParagraphStyle(
        name="CoverTitle", fontSize=28, leading=34, textColor=SAFFRON,
        alignment=TA_CENTER, fontName="Helvetica-Bold", spaceAfter=12
    ))
    styles.add(ParagraphStyle(
        name="CoverSub", fontSize=14, leading=18, textColor=MUTED,
        alignment=TA_CENTER, fontName="Helvetica-Oblique"
    ))
    styles.add(ParagraphStyle(
        name="H1", fontSize=18, leading=22, textColor=SAFFRON,
        fontName="Helvetica-Bold", spaceBefore=16, spaceAfter=10
    ))
    styles.add(ParagraphStyle(
        name="H2", fontSize=13, leading=16, textColor=DARK,
        fontName="Helvetica-Bold", spaceBefore=12, spaceAfter=6
    ))
    styles.add(ParagraphStyle(
        name="Body", fontSize=10, leading=14, textColor=DARK,
        fontName="Helvetica", alignment=TA_JUSTIFY, spaceAfter=6
    ))
    styles.add(ParagraphStyle(
        name="RamBullet", fontSize=10, leading=14, textColor=DARK,
        fontName="Helvetica", leftIndent=14, spaceAfter=3,
        bulletIndent=0, bulletFontName="Helvetica"
    ))
    styles.add(ParagraphStyle(
        name="Caption", fontSize=8, leading=10, textColor=MUTED,
        fontName="Helvetica-Oblique", alignment=TA_CENTER, spaceAfter=8
    ))
    return styles


def make_table(data, col_widths=None, header=True):
    t = Table(data, colWidths=col_widths, repeatRows=1 if header else 0)
    style_cmds = [
        ("FONTNAME", (0, 0), (-1, -1), "Helvetica"),
        ("FONTSIZE", (0, 0), (-1, -1), 9),
        ("TEXTCOLOR", (0, 0), (-1, -1), DARK),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("GRID", (0, 0), (-1, -1), 0.5, colors.HexColor("#D6C4B3")),
        ("ROWBACKGROUNDS", (0, 0), (-1, -1), [colors.white, LIGHT_BG]),
        ("LEFTPADDING", (0, 0), (-1, -1), 6),
        ("RIGHTPADDING", (0, 0), (-1, -1), 6),
        ("TOPPADDING", (0, 0), (-1, -1), 5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
    ]
    if header:
        style_cmds += [
            ("BACKGROUND", (0, 0), (-1, 0), SAFFRON),
            ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
            ("FONTNAME", (0, 0), (-1, 0), "Helvetica-Bold"),
        ]
    t.setStyle(TableStyle(style_cmds))
    return t


def header_footer(canvas, doc):
    canvas.saveState()
    if doc.page > 1:
        canvas.setFont("Helvetica", 8)
        canvas.setFillColor(MUTED)
        canvas.drawString(2*cm, 1.2*cm, "Ramakoti — Technical Documentation")
        canvas.drawRightString(PAGE_W - 2*cm, 1.2*cm, f"Page {doc.page}")
        canvas.setStrokeColor(colors.HexColor("#D6C4B3"))
        canvas.line(2*cm, 1.5*cm, PAGE_W - 2*cm, 1.5*cm)
    canvas.restoreState()


def build_pdf():
    doc = SimpleDocTemplate(
        OUTPUT, pagesize=A4,
        leftMargin=2*cm, rightMargin=2*cm,
        topMargin=2*cm, bottomMargin=2*cm,
        title="Ramakoti Technical Documentation",
        author="Ramakoti Engineering Team"
    )
    s = build_styles()
    story = []
    today = datetime.now().strftime("%B %d, %Y")

    # ── COVER ──────────────────────────────────────────────────────────
    story.append(Spacer(1, 3*cm))
    story.append(Paragraph("Ramakoti", s["CoverTitle"]))
    story.append(Paragraph("Technical &amp; Architecture Documentation", s["CoverSub"]))
    story.append(Spacer(1, 0.5*cm))
    story.append(Paragraph("Count Every Chant. Continue Every Journey.", s["CoverSub"]))
    story.append(Spacer(1, 2*cm))
    story.append(Paragraph(f"Version 1.0.0  |  {today}", s["CoverSub"]))
    story.append(Paragraph("Prepared for Management Review", s["CoverSub"]))
    story.append(PageBreak())

    # ── 1. EXECUTIVE SUMMARY ───────────────────────────────────────────
    story.append(Paragraph("1. Executive Summary", s["H1"]))
    story.append(Paragraph(
        "<b>Ramakoti</b> is a production-ready, offline-first Android application that helps Hindu devotees "
        "accurately count sacred name chanting (Japa / Ramakoti) using real-time on-device voice recognition. "
        "The app eliminates manual finger-counting, preserves chanting history, and provides statistics, goals, "
        "and daily reminders — all while keeping user voice data private on the device.",
        s["Body"]
    ))
    story.append(Spacer(1, 6))
    story.append(make_table([
        ["Metric", "Value"],
        ["Platform", "Android (API 28 – API 35)"],
        ["Architecture", "Clean Architecture + MVVM"],
        ["Offline Support", "Fully offline-first (Room + DataStore)"],
        ["Voice Processing", "On-device SpeechRecognizer"],
        ["Target Users", "Devotees, elderly practitioners, temple visitors"],
        ["App Version", "1.0.0"],
        ["Package ID", "com.ramakoti.app"],
    ], col_widths=[5*cm, 10*cm]))
    story.append(PageBreak())

    # ── 2. PRODUCT OVERVIEW ────────────────────────────────────────────
    story.append(Paragraph("2. Product Overview", s["H1"]))
    story.append(Paragraph("2.1 Problem Statement", s["H2"]))
    story.append(Paragraph(
        "Devotees traditionally count chants using fingers, physical counters, or prayer beads (mala). "
        "These methods are error-prone, inconvenient, and do not preserve historical progress. "
        "Ramakoti solves this with intelligent real-time voice counting.",
        s["Body"]
    ))
    story.append(Paragraph("2.2 Core Features", s["H2"]))
    features = [
        ("Real-time Voice Counting", "Continuous speech recognition counts selected chants automatically"),
        ("Built-in & Custom Chants", "5 predefined chants + user-defined custom chants with aliases"),
        ("Lenient Matching", "50% fuzzy word matching for elderly users with pronunciation variations"),
        ("Session Management", "Start, Pause, Resume, Stop, Reset with auto-save"),
        ("History", "Filter by Today, Yesterday, Week, Month, All Time with delete confirmation"),
        ("Statistics", "Daily/Weekly/Monthly/Yearly bar charts + summary metrics"),
        ("Goals", "Set targets (1K–1M), progress bar, auto-completion detection"),
        ("Settings", "Theme, haptics, lenient mode, daily reminder, backup/restore"),
        ("Daily Reminder", "WorkManager-based notification at user-chosen time"),
        ("Backup & Restore", "JSON export/import of sessions, goals, custom chants, preferences"),
    ]
    story.append(make_table(
        [["Feature", "Description"]] + [[f, d] for f, d in features],
        col_widths=[4.5*cm, 10.5*cm]
    ))
    story.append(PageBreak())

    # ── 3. TECH STACK ──────────────────────────────────────────────────
    story.append(Paragraph("3. Technology Stack", s["H1"]))
    story.append(Paragraph(
        "Ramakoti is built with Google's latest Android development standards using Kotlin, "
        "Jetpack Compose, and Material Design 3. All dependency versions are centrally managed "
        "via Gradle Version Catalog (<font face='Courier'>gradle/libs.versions.toml</font>).",
        s["Body"]
    ))
    story.append(Spacer(1, 6))
    story.append(make_table([
        ["Category", "Technology", "Version"],
        ["Language", "Kotlin", "2.0.21"],
        ["UI Framework", "Jetpack Compose + Material 3", "BOM 2024.12.01"],
        ["Architecture", "Clean Architecture + MVVM", "—"],
        ["Dependency Injection", "Hilt (Dagger)", "2.53.1"],
        ["Database", "Room (SQLite)", "2.6.1"],
        ["Preferences", "DataStore Preferences", "1.1.1"],
        ["Navigation", "Navigation Compose", "2.8.5"],
        ["Async / Reactive", "Kotlin Coroutines + Flow", "1.9.0"],
        ["Background Jobs", "WorkManager + Hilt Worker", "2.10.0"],
        ["Serialization", "Kotlinx Serialization (JSON)", "1.7.3"],
        ["Speech", "Android SpeechRecognizer", "Platform API"],
        ["Animations", "Compose Animation + Lottie", "6.6.2"],
        ["Charts", "Custom Compose BarChart", "Native"],
        ["Build System", "Gradle Kotlin DSL + KSP", "AGP 8.7.3"],
        ["Min / Target SDK", "API 28 (Android 9) / API 35", "—"],
        ["Testing", "JUnit, Truth, MockK, Turbine", "—"],
    ], col_widths=[4*cm, 6*cm, 5*cm]))
    story.append(PageBreak())

    # ── 4. ARCHITECTURE ────────────────────────────────────────────────
    story.append(Paragraph("4. System Architecture", s["H1"]))
    story.append(Paragraph(
        "The application follows <b>Clean Architecture</b> with strict layer separation. "
        "Dependencies flow inward: UI depends on Domain, Data implements Domain contracts. "
        "This ensures testability, maintainability, and future cloud-sync readiness.",
        s["Body"]
    ))
    story.append(Spacer(1, 8))
    story.append(BoxDiagram("Layered Architecture (Clean Architecture + MVVM)", [
        ("Presentation Layer", "Jetpack Compose Screens · ViewModels · Navigation · UI Components"),
        ("Domain Layer", "Use Cases · Domain Models · Repository Interfaces (contracts)"),
        ("Data Layer", "Repository Implementations · Room DAOs · DataStore · Speech Manager · Backup"),
        ("Platform / DI", "Hilt Modules · WorkManager · Android SpeechRecognizer · Notifications"),
    ]))
    story.append(Spacer(1, 12))
    story.append(Paragraph("4.1 Module Structure", s["H2"]))
    story.append(make_table([
        ["Package", "Responsibility"],
        ["ui/", "Compose screens (Home, History, Statistics, Goals, Settings, About, Splash)"],
        ["ui/components/", "Reusable UI: BarChart, AnimatedCounter, ChantPicker, ConfirmDialog"],
        ["ui/theme/", "Material 3 colors, typography, shapes (Saffron/Gold palette)"],
        ["ui/navigation/", "NavGraph, bottom navigation scaffold, route definitions"],
        ["domain/model/", "Chant, ChantSession, Goal, DailyTotal, UserPreferences"],
        ["domain/usecase/", "SaveSession, ObserveHistory, ObserveStatistics, GoalUseCases, etc."],
        ["domain/repository/", "SessionRepository, GoalRepository, PreferencesRepository interfaces"],
        ["data/database/", "Room entities, DAOs, migrations (v1→v2)"],
        ["data/speech/", "SpeechRecognitionManager, ChantNormalizer (exact + fuzzy)"],
        ["data/backup/", "BackupManager (JSON export/import, v2 format)"],
        ["core/reminder/", "ReminderScheduler, ReminderWorker, BootReceiver"],
        ["di/", "Hilt modules: DatabaseModule, RepositoryModule, AppModule"],
    ], col_widths=[4.5*cm, 10.5*cm]))
    story.append(PageBreak())

    # ── 5. DATA FLOW ───────────────────────────────────────────────────
    story.append(Paragraph("5. End-to-End Data Flow", s["H1"]))
    story.append(Paragraph("5.1 Chanting Session Flow", s["H2"]))
    story.append(FlowDiagram([
        "User Opens App",
        "Select Chant",
        "Press Start",
        "Mic Permission",
        "Speech Listen",
        "Count Chants",
        "Press Stop",
        "Save Session",
    ]))
    story.append(Paragraph("Figure 1: User chanting session lifecycle", s["Caption"]))
    story.append(Spacer(1, 8))
    story.append(Paragraph("5.2 Voice Recognition Pipeline", s["H2"]))
    story.append(FlowDiagram([
        "Microphone",
        "SpeechRecognizer",
        "Partial/Final Text",
        "ChantNormalizer",
        "Watermark Count",
        "UI Update",
        "Session Save",
    ]))
    story.append(Paragraph("Figure 2: Voice recognition and counting pipeline", s["Caption"]))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        "<b>Key counting logic:</b><br/>"
        "• Android SpeechRecognizer runs continuously — auto-restarts after each result<br/>"
        "• Partial + final results are both counted using a per-segment watermark (no double-count)<br/>"
        "• ChantNormalizer supports exact matching and 50% fuzzy matching (Levenshtein distance)<br/>"
        "• Only the selected chant (and its aliases) increment the counter<br/>"
        "• System beeps are suppressed during active sessions for a peaceful experience",
        s["Body"]
    ))
    story.append(PageBreak())

    # ── 6. DATA STORAGE ────────────────────────────────────────────────
    story.append(Paragraph("6. Data Storage", s["H1"]))
    story.append(Paragraph("6.1 Room Database (ramakoti.db)", s["H2"]))
    story.append(Paragraph(
        "All persistent structured data is stored in a local SQLite database via Room ORM. "
        "The database is the <b>single source of truth</b> for sessions, goals, and custom chants. "
        "All read APIs expose Kotlin <font face='Courier'>Flow</font> for reactive UI updates.",
        s["Body"]
    ))
    story.append(Spacer(1, 6))

    story.append(Paragraph("<b>Table: sessions</b>", s["Body"]))
    story.append(make_table([
        ["Column", "Type", "Description"],
        ["id", "INTEGER (PK)", "Auto-generated session ID"],
        ["chant_id", "TEXT", "Selected chant identifier (built-in or custom_N)"],
        ["date", "TEXT", "ISO date (YYYY-MM-DD)"],
        ["start_time_ms", "INTEGER", "Session start epoch millis"],
        ["end_time_ms", "INTEGER", "Session end epoch millis"],
        ["duration_ms", "INTEGER", "Total chanting duration"],
        ["count", "INTEGER", "Total chants in session"],
        ["created_at_ms", "INTEGER", "Record creation timestamp"],
        ["updated_at_ms", "INTEGER", "Last update timestamp"],
    ], col_widths=[3.5*cm, 3*cm, 8.5*cm]))
    story.append(Spacer(1, 8))

    story.append(Paragraph("<b>Table: goals</b>", s["Body"]))
    story.append(make_table([
        ["Column", "Type", "Description"],
        ["id", "INTEGER (PK)", "Auto-generated goal ID"],
        ["target", "INTEGER", "Target chant count (e.g. 1000, 100000)"],
        ["chant_id", "TEXT (nullable)", "Optional chant scope"],
        ["created_at_ms", "INTEGER", "Goal creation timestamp"],
        ["completed_at_ms", "INTEGER (nullable)", "Completion timestamp"],
    ], col_widths=[3.5*cm, 3.5*cm, 8*cm]))
    story.append(Spacer(1, 8))

    story.append(Paragraph("<b>Table: custom_chants (v2 migration)</b>", s["Body"]))
    story.append(make_table([
        ["Column", "Type", "Description"],
        ["id", "INTEGER (PK)", "Auto-generated chant ID"],
        ["display_name", "TEXT", "User-visible chant name"],
        ["primary_phrase", "TEXT", "Phrase to match in speech"],
        ["aliases", "TEXT", "Semicolon-separated alternate pronunciations"],
        ["created_at_ms", "INTEGER", "Creation timestamp"],
    ], col_widths=[3.5*cm, 3*cm, 8.5*cm]))
    story.append(Spacer(1, 12))

    story.append(Paragraph("6.2 DataStore Preferences (ramakoti_prefs)", s["H2"]))
    story.append(make_table([
        ["Key", "Type", "Default", "Purpose"],
        ["theme_mode", "String", "SYSTEM", "Light / Dark / System theme"],
        ["dynamic_color", "Boolean", "false", "Material You dynamic colors"],
        ["selected_chant", "String", "sri_rama", "Currently selected chant ID"],
        ["haptics", "Boolean", "true", "Vibration on each count"],
        ["sound", "Boolean", "false", "Sound cue on count"],
        ["reminder_enabled", "Boolean", "false", "Daily reminder toggle"],
        ["reminder_hour", "Int", "7", "Reminder hour (0-23)"],
        ["reminder_minute", "Int", "0", "Reminder minute (0-59)"],
        ["language", "String", "system", "App language preference"],
        ["lenient_matching", "Boolean", "true", "50% fuzzy chant matching"],
    ], col_widths=[3.5*cm, 2*cm, 2.5*cm, 7*cm]))
    story.append(Spacer(1, 12))

    story.append(Spacer(1, 12))

    story.append(Paragraph("6.3 Backup Format (JSON v2)", s["H2"]))
    story.append(Paragraph(
        "Users can export all data to a portable JSON file and restore on another device. "
        "Backup includes: sessions, goals, custom chants (with stable IDs), and preferences. "
        "Backward compatible with v1 backups (without custom chants).",
        s["Body"]
    ))
    story.append(Spacer(1, 12))

    story.append(Paragraph("6.4 Entity Relationship Diagram", s["H2"]))
    story.append(ErdDiagram())
    story.append(Paragraph("Figure 3: Data storage entity relationships", s["Caption"]))
    story.append(Spacer(1, 8))

    story.append(Paragraph("6.5 Built-in Chant Catalog", s["H2"]))
    story.append(make_table([
        ["ID", "Display Name", "Primary Phrase"],
        ["sri_rama", "Sri Rama", "sri rama"],
        ["jai_sri_ram", "Jai Sri Ram", "jai sri ram"],
        ["om_namah_shivaya", "Om Namah Shivaya", "om namah shivaya"],
        ["om_namo_narayanaya", "Om Namo Narayanaya", "om namo narayanaya"],
        ["hare_rama_hare_krishna", "Hare Rama Hare Krishna", "hare rama hare krishna"],
    ], col_widths=[4.5*cm, 5*cm, 5.5*cm]))
    story.append(Paragraph(
        "Each built-in chant includes 5–10 pronunciation aliases. Custom chants are stored in "
        "the custom_chants table with user-defined aliases (semicolon-separated).",
        s["Body"]
    ))
    story.append(PageBreak())

    # ── 7. SCREENS ─────────────────────────────────────────────────────
    story.append(Paragraph("7. Application Screens", s["H1"]))
    story.append(make_table([
        ["Screen", "Route", "Key Functionality"],
        ["Splash", "/splash", "Branded intro animation, loads preferences"],
        ["Home", "/home", "Live counter, start/pause/stop, chant picker, today/total counts"],
        ["History", "/history", "Session list with filters, delete confirmation, undo"],
        ["Statistics", "/statistics", "Bar charts (Daily/Weekly/Monthly/Yearly), summary cards"],
        ["Goals", "/goals", "Set/edit goals, progress bar, completion detection"],
        ["Settings", "/settings", "Theme, lenient mode, haptics, reminder, backup/restore"],
        ["About", "/about", "App info, privacy policy, version"],
    ], col_widths=[2.5*cm, 2.5*cm, 10*cm]))
    story.append(Spacer(1, 12))
    story.append(Paragraph("7.1 Navigation Structure", s["H2"]))
    story.append(Paragraph(
        "Bottom navigation bar provides persistent access to: <b>Home</b>, <b>History</b>, "
        "<b>Statistics</b>, <b>Goals</b>, and <b>Settings</b>. Splash is the entry point "
        "(non-returnable). About is accessed from Settings.",
        s["Body"]
    ))
    story.append(PageBreak())

    # ── 8. SECURITY & PRIVACY ──────────────────────────────────────────
    story.append(Paragraph("8. Security &amp; Privacy", s["H1"]))
    story.append(make_table([
        ["Aspect", "Implementation"],
        ["Voice Data", "Processed on-device only; never recorded, stored, or transmitted"],
        ["Network", "No network permission required for core features"],
        ["Permissions", "RECORD_AUDIO (required), POST_NOTIFICATIONS (optional, Android 13+)"],
        ["Local Storage", "SQLite + DataStore on device internal storage"],
        ["Backup", "User-initiated JSON export to device storage (SAF picker)"],
        ["Android Backup", "Configured via backup_rules.xml for device transfer"],
        ["ProGuard", "Enabled in release builds with custom rules"],
        ["No Account", "No login, no cloud account, no analytics tracking"],
    ], col_widths=[4*cm, 11*cm]))
    story.append(PageBreak())

    # ── 9. TESTING ─────────────────────────────────────────────────────
    story.append(Paragraph("9. Testing Strategy", s["H1"]))
    story.append(make_table([
        ["Test File", "Coverage Area", "Test Count"],
        ["ChantNormalizerTest.kt", "Exact + fuzzy matching, Levenshtein, edge cases", "27+"],
        ["CustomChantEntityTest.kt", "Alias encode/decode, domain mapping", "3"],
        ["CustomChantUseCasesTest.kt", "Add/update/delete custom chants", "6"],
        ["SaveSessionUseCaseTest.kt", "Session persistence logic", "2"],
    ], col_widths=[5*cm, 6*cm, 4*cm]))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        "Architecture is designed for unit testability: Use Cases receive dependencies via constructor "
        "injection, DateProvider is mockable, and Repository interfaces allow fake implementations.",
        s["Body"]
    ))
    story.append(PageBreak())

    # ── 10. DEPLOYMENT ─────────────────────────────────────────────────
    story.append(Paragraph("10. Build &amp; Deployment", s["H1"]))
    story.append(make_table([
        ["Item", "Detail"],
        ["Build Tool", "Android Studio Ladybug+ / Gradle 8.10.2"],
        ["Release Build", "Minify + Shrink Resources enabled (ProGuard)"],
        ["Debug Build", "Application ID suffix: .debug"],
        ["Version Code", "1"],
        ["Version Name", "1.0.0"],
        ["Distribution", "Google Play Store (APK/AAB)"],
        ["Device Requirement", "Microphone hardware required"],
    ], col_widths=[4*cm, 11*cm]))
    story.append(Spacer(1, 12))

    story.append(Paragraph("11. Future Roadmap", s["H1"]))
    roadmap = [
        "Cloud backup with Google account sync",
        "Wear OS companion app for wrist counting",
        "Home screen widgets for quick count view",
        "Temple Mode for group chanting sessions",
        "Achievements and milestone badges",
        "Multi-language UI (Hindi, Tamil, Telugu, Kannada)",
        "AI-powered noise filtering for noisy environments",
    ]
    for item in roadmap:
        story.append(Paragraph(f"• {item}", s["RamBullet"]))
    story.append(Spacer(1, 20))
    story.append(HRFlowable(width="100%", thickness=1, color=SAFFRON))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        f"<i>Document generated on {today}. Ramakoti v1.0.0 — Confidential.</i>",
        s["Caption"]
    ))

    doc.build(story, onFirstPage=header_footer, onLaterPages=header_footer)
    print(f"PDF generated: {OUTPUT}")


if __name__ == "__main__":
    build_pdf()
