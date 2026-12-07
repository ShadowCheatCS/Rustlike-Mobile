package com.wildland.survival

import android.app.Activity
import android.opengl.GLSurfaceView
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class MainActivity : Activity() {
    private lateinit var renderer: GameRenderer
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleText.language = getSharedPreferences("wildland_settings", MODE_PRIVATE).getString("language", "ru") ?: "ru"
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        showMainMenu()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun styledButton(label: String, primary: Boolean = false, onClick: () -> Unit): android.widget.TextView {
        return android.widget.TextView(this).apply {
            text = LocaleText.t(label)
            gravity = android.view.Gravity.CENTER
            textSize = 15f
            letterSpacing = .08f
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(15), dp(18), dp(15))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(if (primary) Color.rgb(112, 137, 65) else Color.argb(205, 18, 27, 24))
                cornerRadius = dp(5).toFloat()
                setStroke(dp(1), if (primary) Color.rgb(173, 190, 113) else Color.rgb(91, 108, 91))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun showMainMenu() {
        val root = FrameLayout(this)
        root.addView(MenuBackdrop(this), FrameLayout.LayoutParams(-1, -1))
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(28), dp(34), dp(28), dp(22))
        }
        val top = android.widget.TextView(this).apply {
            text = "WILDLAND\nSURVIVAL"
            setTextColor(Color.WHITE); textSize = 38f
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            letterSpacing = .09f
            setShadowLayer(12f, 2f, 3f, Color.BLACK)
        }
        content.addView(top)
        val sub = android.widget.TextView(this).apply {
            text = "SURVIVE THE WILD  •  SOLO EXPERIENCE"
            setTextColor(Color.rgb(205, 215, 187)); textSize = 11f; letterSpacing = .14f
            setPadding(0, dp(5), 0, dp(22))
        }
        content.addView(sub)
        content.addView(android.view.View(this), android.widget.LinearLayout.LayoutParams(1, 0, 1f))
        val play = styledButton("▶   ИГРАТЬ", true) { showServerLobby() }
        content.addView(play, android.widget.LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(10) })
        val servers = styledButton("ВЫБОР СЕРВЕРА") { showServerLobby() }
        content.addView(servers, android.widget.LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(9) })
        val settings = styledButton("НАСТРОЙКИ") { showSettings() }
        content.addView(settings, android.widget.LinearLayout.LayoutParams(-1, dp(48)))
        val bottom = android.widget.TextView(this).apply {
            text = "EARLY ACCESS  •  BUILD 0.4\nLOCAL WORLD  •  NO ONLINE PLAYERS"
            setTextColor(Color.rgb(193, 204, 179)); textSize = 9f; letterSpacing = .12f
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }
        content.addView(bottom)
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun showSettings() {
        val languages = arrayOf(
            "Русский", "English", "Nederlands", "Deutsch", "Français", "Español",
            "Türkçe", "Українська", "Polski", "Português", "中文", "日本語", "العربية", "हिन्दी"
        )
        val codes = arrayOf("ru","en","nl","de","fr","es","tr","uk","pl","pt","zh","ja","ar","hi")
        val current = codes.indexOf(LocaleText.language).coerceAtLeast(0)
        android.app.AlertDialog.Builder(this)
            .setTitle(LocaleText.t("НАСТРОЙКИ"))
            .setSingleChoiceItems(languages, current) { dialog, which ->
                LocaleText.language = codes[which]
                getSharedPreferences("wildland_settings", MODE_PRIVATE).edit().putString("language", codes[which]).apply()
                dialog.dismiss()
                showMainMenu()
            }
            .setNegativeButton(LocaleText.t("ЗАКРЫТЬ"), null)
            .show()
    }

    private fun showServerLobby() {
        val bg = android.graphics.drawable.GradientDrawable().apply {
            colors = intArrayOf(Color.rgb(42, 55, 39), Color.rgb(12, 19, 17), Color.rgb(7, 11, 10))
            orientation = android.graphics.drawable.GradientDrawable.Orientation.TL_BR
        }
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(28, 18, 28, 18)
            background = bg
        }
        val title = android.widget.TextView(this).apply {
            text = "WILDLAND  SURVIVAL"
            setTextColor(Color.WHITE); textSize = 29f
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            letterSpacing = .08f
        }
        root.addView(title)
        val subtitle = android.widget.TextView(this).apply {
            text = "ВЫБОР МИРА  •  ПОДГОТОВЬСЯ К ВЫЖИВАНИЮ"
            setTextColor(Color.rgb(190, 207, 190)); textSize = 12f
            setPadding(2, 3, 0, 12)
        }
        root.addView(subtitle)
        val info = android.widget.TextView(this).apply {
            text = "Серверы доступны в меню. Онлайн-игроков пока нет — каждый мир запускается локально на этом устройстве."
            setTextColor(Color.rgb(224, 214, 178)); textSize = 13f
            setPadding(12, 9, 12, 9)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.argb(95, 205, 176, 100)); cornerRadius = 12f
            }
        }
        root.addView(info)
        val scroll = android.widget.ScrollView(this)
        val list = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(0, 10, 0, 0)
        }
        val servers = listOf(
            Triple("EU • OFFICIAL 01", "PvE  |  Лесная долина  |  Нормальная сложность", "РЕКОМЕНДУЕМ"),
            Triple("EU • PVP 01", "PvP  |  Заброшенный берег  |  Высокая сложность", "БОЕВОЙ РЕЖИМ"),
            Triple("EU • BEGINNER", "PvE  |  Тихая поляна  |  Для новичков", "НОВИЧКАМ")
        )
        servers.forEachIndexed { index, server ->
            val card = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(15, 11, 15, 11)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.argb(220, 25, 39, 32))
                    setStroke(1, Color.rgb(82, 112, 82)); cornerRadius = 15f
                }
            }
            val name = android.widget.TextView(this).apply {
                text = server.first
                setTextColor(Color.WHITE); textSize = 18f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            card.addView(name)
            val details = android.widget.TextView(this).apply {
                text = server.second
                setTextColor(Color.rgb(195, 205, 190)); textSize = 12f
                setPadding(0, 4, 0, 5)
            }
            card.addView(details)
            val status = android.widget.TextView(this).apply {
                text = "● ДОСТУПЕН ДЛЯ ЛОКАЛЬНОЙ ИГРЫ     •     ОНЛАЙН: НЕТ"
                setTextColor(Color.rgb(224, 190, 112)); textSize = 10f
            }
            card.addView(status)
            val join = android.widget.Button(this).apply {
                text = if(index == 0) "ВОЙТИ НА СЕРВЕР  •  ${server.third}" else "ВЫБРАТЬ И ВОЙТИ"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(75, 111, 72)); cornerRadius = 12f
                }
                setOnClickListener { startSelectedWorld(server.first) }
            }
            card.addView(join)
            val params = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
            list.addView(card, params)
        }
        scroll.addView(list)
        root.addView(scroll, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        val footer = android.widget.TextView(this).apply {
            text = "WILDLAND SURVIVAL  •  BUILD 0.2  •  SOLO"
            setTextColor(Color.rgb(125, 145, 128)); textSize = 10f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 6, 0, 0)
        }
        root.addView(footer)
        setContentView(root)
    }

    private fun startSelectedWorld(serverName: String) {
        val root = FrameLayout(this)
        val gl = GLSurfaceView(this)
        gl.setEGLContextClientVersion(2)
        renderer = GameRenderer()
        gl.setRenderer(renderer)
        gl.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        root.addView(gl)
        root.addView(GameOverlay(this, renderer))
        setContentView(root)
    }
}


private object LocaleText {
    var language: String = "ru"
    private val translations = mapOf(
        "en" to mapOf("ИГРАТЬ" to "PLAY", "ВЫБОР СЕРВЕРА" to "SERVER LIST", "НАСТРОЙКИ" to "SETTINGS", "ЗАКРЫТЬ" to "CLOSE",
            "GATHER" to "GATHER", "BUILD" to "BUILD", "ATTACK" to "ATTACK", "DOOR" to "DOOR", "EAT" to "EAT", "HUNT" to "HUNT", "INVENTORY" to "INVENTORY",
            "EDIT UI" to "EDIT UI", "SAVE UI" to "SAVE UI", "RESET" to "RESET", "DRAG BUTTONS TO MOVE" to "DRAG BUTTONS TO MOVE",
            "ВЫБЕРИ ПОСТРОЙКУ" to "CHOOSE BUILDING", "ФУНДАМЕНТ" to "FOUNDATION", "СТЕНЫ" to "WALLS", "ДВЕРЬ" to "DOOR", "ПОТОЛОК" to "CEILING"),
        "nl" to mapOf("ИГРАТЬ" to "SPELEN", "ВЫБОР СЕРВЕРА" to "WERELDEN", "НАСТРОЙКИ" to "INSTELLINGEN", "ЗАКРЫТЬ" to "SLUITEN",
            "GATHER" to "VERZAMEL", "BUILD" to "BOUWEN", "ATTACK" to "AANVALLEN", "DOOR" to "DEUR", "EAT" to "ETEN", "HUNT" to "JAGEN", "INVENTORY" to "INVENTARIS",
            "EDIT UI" to "KNOPPEN", "SAVE UI" to "OPSLAAN", "RESET" to "RESET", "ВЫБЕРИ ПОСТРОЙКУ" to "KIES BOUWWERK", "ФУНДАМЕНТ" to "FUNDAMENT", "СТЕНЫ" to "MUREN", "ДВЕРЬ" to "DEUR", "ПОТОЛОК" to "DAK"),
        "de" to mapOf("ИГРАТЬ" to "SPIELEN", "ВЫБОР СЕРВЕРА" to "WELTEN", "НАСТРОЙКИ" to "EINSTELLUNGEN", "ЗАКРЫТЬ" to "SCHLIESSEN",
            "GATHER" to "SAMMELN", "BUILD" to "BAUEN", "ATTACK" to "ANGRIFF", "DOOR" to "TÜR", "EAT" to "ESSEN", "HUNT" to "JAGEN", "INVENTORY" to "INVENTAR",
            "EDIT UI" to "UI ÄNDERN", "SAVE UI" to "SPEICHERN", "RESET" to "RESET", "ВЫБЕРИ ПОСТРОЙКУ" to "BAUTEIL WÄHLEN", "ФУНДАМЕНТ" to "FUNDAMENT", "СТЕНЫ" to "WÄNDE", "ДВЕРЬ" to "TÜR", "ПОТОЛОК" to "DECKE"),
        "fr" to mapOf("ИГРАТЬ" to "JOUER", "ВЫБОР СЕРВЕРА" to "MONDES", "НАСТРОЙКИ" to "PARAMÈTRES", "ЗАКРЫТЬ" to "FERMER",
            "GATHER" to "RÉCOLTER", "BUILD" to "CONSTRUIRE", "ATTACK" to "ATTAQUER", "DOOR" to "PORTE", "EAT" to "MANGER", "HUNT" to "CHASSER", "INVENTORY" to "INVENTAIRE",
            "EDIT UI" to "MODIFIER UI", "SAVE UI" to "ENREGISTRER", "RESET" to "RÉINITIALISER", "ВЫБЕРИ ПОСТРОЙКУ" to "CHOISIR", "ФУНДАМЕНТ" to "FONDATION", "СТЕНЫ" to "MURS", "ДВЕРЬ" to "PORTE", "ПОТОЛОК" to "TOIT"),
        "es" to mapOf("ИГРАТЬ" to "JUGAR", "ВЫБОР СЕРВЕРА" to "MUNDOS", "НАСТРОЙКИ" to "AJUSTES", "ЗАКРЫТЬ" to "CERRAR",
            "GATHER" to "RECOGER", "BUILD" to "CONSTRUIR", "ATTACK" to "ATACAR", "DOOR" to "PUERTA", "EAT" to "COMER", "HUNT" to "CAZAR", "INVENTORY" to "INVENTARIO",
            "EDIT UI" to "EDITAR UI", "SAVE UI" to "GUARDAR", "RESET" to "REINICIAR", "ВЫБЕРИ ПОСТРОЙКУ" to "ELEGIR PIEZA", "ФУНДАМЕНТ" to "CIMIENTO", "СТЕНЫ" to "PAREDES", "ДВЕРЬ" to "PUERTA", "ПОТОЛОК" to "TECHO"),
        "tr" to mapOf("ИГРАТЬ" to "OYNA", "ВЫБОР СЕРВЕРА" to "DÜNYALAR", "НАСТРОЙКИ" to "AYARLAR", "ЗАКРЫТЬ" to "KAPAT",
            "GATHER" to "TOPLA", "BUILD" to "İNŞA ET", "ATTACK" to "SALDIR", "DOOR" to "KAPI", "EAT" to "YE", "HUNT" to "AVLAN", "INVENTORY" to "ENVANTER",
            "EDIT UI" to "DÜZENLE", "SAVE UI" to "KAYDET", "RESET" to "SIFIRLA", "ВЫБЕРИ ПОСТРОЙКУ" to "YAPI SEÇ", "ФУНДАМЕНТ" to "TEMEL", "СТЕНЫ" to "DUVARLAR", "ДВЕРЬ" to "KAPI", "ПОТОЛОК" to "TAVAN"),
        "uk" to mapOf("ИГРАТЬ" to "ГРАТИ", "ВЫБОР СЕРВЕРА" to "ВИБІР СВІТУ", "НАСТРОЙКИ" to "НАЛАШТУВАННЯ", "ЗАКРЫТЬ" to "ЗАКРИТИ",
            "GATHER" to "ЗБИРАТИ", "BUILD" to "БУДУВАТИ", "ATTACK" to "АТАКА", "DOOR" to "ДВЕРІ", "EAT" to "ЇСТИ", "HUNT" to "ПОЛЮВАТИ", "INVENTORY" to "ІНВЕНТАР",
            "EDIT UI" to "ЗМІНИТИ UI", "SAVE UI" to "ЗБЕРЕГТИ", "RESET" to "СКИНУТИ", "ВЫБЕРИ ПОСТРОЙКУ" to "ОБЕРИ БУДІВЛЮ", "ФУНДАМЕНТ" to "ФУНДАМЕНТ", "СТЕНЫ" to "СТІНИ", "ДВЕРЬ" to "ДВЕРІ", "ПОТОЛОК" to "ДАХ"),
        "pl" to mapOf("ИГРАТЬ" to "GRAJ", "ВЫБОР СЕРВЕРА" to "ŚWIATY", "НАСТРОЙКИ" to "USTAWIENIA", "ЗАКРЫТЬ" to "ZAMKNIJ",
            "GATHER" to "ZBIERZ", "BUILD" to "BUDUJ", "ATTACK" to "ATAKUJ", "DOOR" to "DRZWI", "EAT" to "JEDZ", "HUNT" to "POLOWANIE", "INVENTORY" to "EKWIPUNEK",
            "EDIT UI" to "EDYTUJ UI", "SAVE UI" to "ZAPISZ", "RESET" to "RESET", "ВЫБЕРИ ПОСТРОЙКУ" to "WYBIERZ BUDOWLĘ", "ФУНДАМЕНТ" to "FUNDAMENT", "СТЕНЫ" to "ŚCIANY", "ДВЕРЬ" to "DRZWI", "ПОТОЛОК" to "SUFIT"),
        "pt" to mapOf("ИГРАТЬ" to "JOGAR", "ВЫБОР СЕРВЕРА" to "MUNDOS", "НАСТРОЙКИ" to "DEFINIÇÕES", "ЗАКРЫТЬ" to "FECHAR",
            "GATHER" to "RECOLHER", "BUILD" to "CONSTRUIR", "ATTACK" to "ATACAR", "DOOR" to "PORTA", "EAT" to "COMER", "HUNT" to "CAÇAR", "INVENTORY" to "INVENTÁRIO",
            "EDIT UI" to "EDITAR UI", "SAVE UI" to "GUARDAR", "RESET" to "REINICIAR", "ВЫБЕРИ ПОСТРОЙКУ" to "ESCOLHER PEÇA", "ФУНДАМЕНТ" to "FUNDAÇÃO", "СТЕНЫ" to "PAREDES", "ДВЕРЬ" to "PORTA", "ПОТОЛОК" to "TETO"),
        "zh" to mapOf("ИГРАТЬ" to "开始游戏", "ВЫБОР СЕРВЕРА" to "选择世界", "НАСТРОЙКИ" to "设置", "ЗАКРЫТЬ" to "关闭",
            "GATHER" to "采集", "BUILD" to "建造", "ATTACK" to "攻击", "DOOR" to "门", "EAT" to "进食", "HUNT" to "狩猎", "INVENTORY" to "背包",
            "EDIT UI" to "编辑界面", "SAVE UI" to "保存", "RESET" to "重置", "ВЫБЕРИ ПОСТРОЙКУ" to "选择建筑", "ФУНДАМЕНТ" to "地基", "СТЕНЫ" to "墙壁", "ДВЕРЬ" to "门", "ПОТОЛОК" to "天花板"),
        "ja" to mapOf("ИГРАТЬ" to "プレイ", "ВЫБОР СЕРВЕРА" to "ワールド選択", "НАСТРОЙКИ" to "設定", "ЗАКРЫТЬ" to "閉じる",
            "GATHER" to "採集", "BUILD" to "建築", "ATTACK" to "攻撃", "DOOR" to "ドア", "EAT" to "食べる", "HUNT" to "狩り", "INVENTORY" to "持ち物",
            "EDIT UI" to "UI編集", "SAVE UI" to "保存", "RESET" to "リセット", "ВЫБЕРИ ПОСТРОЙКУ" to "建築を選択", "ФУНДАМЕНТ" to "基礎", "СТЕНЫ" to "壁", "ДВЕРЬ" to "ドア", "ПОТОЛОК" to "天井"),
        "ar" to mapOf("ИГРАТЬ" to "العب", "ВЫБОР СЕРВЕРА" to "العوالم", "НАСТРОЙКИ" to "الإعدادات", "ЗАКРЫТЬ" to "إغلاق",
            "GATHER" to "اجمع", "BUILD" to "ابنِ", "ATTACK" to "هجوم", "DOOR" to "باب", "EAT" to "كل", "HUNT" to "صيد", "INVENTORY" to "المخزون",
            "EDIT UI" to "تعديل", "SAVE UI" to "حفظ", "RESET" to "إعادة", "ВЫБЕРИ ПОСТРОЙКУ" to "اختر البناء", "ФУНДАМЕНТ" to "أساس", "СТЕНЫ" to "جدران", "ДВЕРЬ" to "باب", "ПОТОЛОК" to "سقف"),
        "hi" to mapOf("ИГРАТЬ" to "खेलें", "ВЫБОР СЕРВЕРА" to "दुनिया चुनें", "НАСТРОЙКИ" to "सेटिंग्स", "ЗАКРЫТЬ" to "बंद करें",
            "GATHER" to "इकट्ठा", "BUILD" to "बनाएं", "ATTACK" to "हमला", "DOOR" to "दरवाज़ा", "EAT" to "खाएं", "HUNT" to "शिकार", "INVENTORY" to "इन्वेंटरी",
            "EDIT UI" to "बदलें", "SAVE UI" to "सहेजें", "RESET" to "रीसेट", "ВЫБЕРИ ПОСТРОЙКУ" to "निर्माण चुनें", "ФУНДАМЕНТ" to "नींव", "СТЕНЫ" to "दीवारें", "ДВЕРЬ" to "दरवाज़ा", "ПОТОЛОК" to "छत")
    )
    fun t(value: String): String {
        val key = when(value) { "▶   ИГРАТЬ" -> "ИГРАТЬ"; else -> value }
        return translations[language]?.get(key) ?: value
    }
}

private class MenuBackdrop(ctx: android.content.Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        paint.shader = android.graphics.LinearGradient(0f, 0f, w, h,
            intArrayOf(Color.rgb(91,112,91), Color.rgb(42,65,57), Color.rgb(12,20,19)),
            null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,w,h,paint); paint.shader = null
        paint.color = Color.argb(95,235,219,158)
        canvas.drawCircle(w*.78f,h*.24f,min(w,h)*.105f,paint)
        paint.color = Color.rgb(72,91,72)
        val ridge = android.graphics.Path().apply {
            moveTo(0f,h*.53f); lineTo(w*.18f,h*.31f); lineTo(w*.34f,h*.49f)
            lineTo(w*.57f,h*.27f); lineTo(w*.78f,h*.48f); lineTo(w,h*.34f); lineTo(w,h); lineTo(0f,h); close()
        }
        canvas.drawPath(ridge,paint)
        paint.color = Color.rgb(35,52,42)
        val hills = android.graphics.Path().apply {
            moveTo(0f,h*.62f); lineTo(w*.22f,h*.45f); lineTo(w*.43f,h*.61f)
            lineTo(w*.68f,h*.43f); lineTo(w,h*.59f); lineTo(w,h); lineTo(0f,h); close()
        }
        canvas.drawPath(hills,paint)
        paint.color = Color.rgb(18,30,24)
        canvas.drawRect(0f,h*.68f,w,h,paint)
        for (i in 0..10) {
            val x = i*w/10f
            val base = h*(.69f + (i%3)*.035f)
            paint.color = if(i%2==0) Color.rgb(17,29,23) else Color.rgb(22,35,27)
            val path = android.graphics.Path().apply {
                moveTo(x,base); lineTo(x-w*.045f,base-h*.20f); lineTo(x-w*.012f,base-h*.16f)
                lineTo(x,base-h*.29f); lineTo(x+w*.014f,base-h*.16f); lineTo(x+w*.045f,base-h*.20f); close()
            }
            canvas.drawPath(path,paint)
            canvas.drawRect(x-w*.008f,base-h*.11f,x+w*.008f,base,paint)
        }
        paint.shader = android.graphics.LinearGradient(0f,0f,0f,h,
            intArrayOf(Color.argb(15,0,0,0),Color.argb(35,0,0,0),Color.argb(225,0,0,0)),
            null,android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,w,h,paint); paint.shader=null
    }
}

private class GameOverlay(ctx: android.content.Context, private val game: GameRenderer) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var leftId = -1
    private var rightId = -1
    private var originX = 0f
    private var originY = 0f
    private var knobX = 0f
    private var knobY = 0f
    private var lookX = 0f
    private var lookY = 0f
    private var wood = 0
    private var stone = 0
    private var food = 0
    private var metal = 0
    private var sulfur = 0
    private var hasSpear = false
    private var weaponEquipped = false
    private var buildStage = 0
    private var buildMenuOpen = false
    private val tones = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 55)
    private var hasAxe = false
    private var hasPickaxe = false
    private var equippedTool = "stone"
    private var inventoryOpen = false
    private var uiEditMode = false
    private var draggingButton = -1
    private var dragPointerId = -1
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    private val buttonX = FloatArray(7) { Float.NaN }
    private val buttonY = FloatArray(7) { Float.NaN }
    private val buttonNames = arrayOf("GATHER", "BUILD", "ATTACK", "DOOR", "EAT", "HUNT", "INVENTORY")
    private val uiPrefs = ctx.getSharedPreferences("wildland_ui", android.content.Context.MODE_PRIVATE)
    private var hp = 100
    private var hunger = 100f
    private var thirst = 100f
    private var notice = "WILDLAND 3D  •  SURVIVE"
    private var noticeAt = System.currentTimeMillis()
    private var tick = System.currentTimeMillis()

    override fun onDraw(c: Canvas) {
        val now = System.currentTimeMillis()
        val dt = ((now - tick).coerceAtMost(1000L)) / 1000f
        tick = now
        hunger = (hunger - dt * .12f).coerceAtLeast(0f)
        thirst = (thirst - dt * .18f).coerceAtLeast(0f)
        if (hunger == 0f || thirst == 0f) hp = (hp - 1).coerceAtLeast(0)
        p.color = Color.argb(175, 10, 17, 15)
        c.drawRoundRect(18f,18f,360f,112f,16f,16f,p)
        p.color = Color.WHITE; p.textSize=19f; p.textAlign=Paint.Align.LEFT
        c.drawText("♥ " + hp + "   WOOD " + wood + "   STONE " + stone + "   METAL " + metal,32f,48f,p)
        p.textSize=14f; p.color=Color.rgb(240,210,120)
        c.drawText("SULFUR " + sulfur + "   FOOD " + food + "   HUNGER " + hunger.toInt() + "   WATER " + thirst.toInt(),32f,76f,p)

        val cx = if (leftId == -1) 92f else originX
        val cy = if (leftId == -1) height-105f else originY
        p.color=Color.argb(105,255,255,255); c.drawCircle(cx,cy,60f,p)
        p.color=Color.argb(190,230,230,220)
        c.drawCircle(if(leftId == -1) cx else knobX,if(leftId == -1) cy else knobY,23f,p)

        ensureButtonPositions()
        for (i in buttonNames.indices) {
            action(c,buttonX[i],buttonY[i],LocaleText.t(buttonNames[i]))
            if (uiEditMode) {
                p.style=Paint.Style.STROKE; p.strokeWidth=3f; p.color=Color.rgb(245,205,90)
                c.drawRoundRect(buttonX[i],buttonY[i],buttonX[i]+126f,buttonY[i]+49f,12f,12f,p)
                p.style=Paint.Style.FILL
            }
        }
        action(c,width-150f,height-405f,LocaleText.t(if(uiEditMode) "SAVE UI" else "EDIT UI"))
        if(uiEditMode) {
            action(c,width-290f,height-405f,LocaleText.t("RESET"))
            p.color=Color.WHITE;p.textAlign=Paint.Align.CENTER;p.textSize=16f
            c.drawText(LocaleText.t("DRAG BUTTONS TO MOVE"),width/2f,height*.16f,p)
        }
        if (inventoryOpen) drawInventory(c)
        if (buildMenuOpen) drawBuildMenu(c)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=17f
        if(now-noticeAt<2300L) c.drawText(notice,width/2f,height*.18f,p)
        p.color=Color.argb(150,255,255,255); p.strokeWidth=3f
        c.drawLine(width*.68f,height*.48f,width*.72f,height*.48f,p)
        c.drawLine(width*.70f,height*.46f,width*.70f,height*.50f,p)
        postInvalidateOnAnimation()
    }

    private fun drawBuildMenu(c:Canvas) {
        val left=width/2f-170f
        val top=height*.30f
        p.color=Color.argb(238,10,17,14); c.drawRoundRect(left,top,left+340f,top+286f,18f,18f,p)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=20f
        c.drawText(LocaleText.t("ВЫБЕРИ ПОСТРОЙКУ"),width/2f,top+30f,p)
        val names=arrayOf("ФУНДАМЕНТ","СТЕНЫ","ДВЕРЬ","ПОТОЛОК")
        val costs=arrayOf("12 WOOD + 6 STONE","8 WOOD + 3 STONE","6 WOOD + 4 STONE","10 WOOD + 5 STONE")
        for(i in names.indices) {
            val y=top+43f+i*58f
            p.color=if(i==buildStage) Color.rgb(83,116,66) else Color.rgb(39,57,45)
            c.drawRoundRect(left+12f,y,left+328f,y+50f,9f,9f,p)
            p.color=Color.WHITE; p.textAlign=Paint.Align.LEFT; p.textSize=16f
            c.drawText(LocaleText.t(names[i]),left+25f,y+21f,p)
            p.textSize=11f; p.color=Color.rgb(218,211,183)
            c.drawText(costs[i],left+25f,y+39f,p)
        }
        p.color=Color.rgb(200,210,195); p.textAlign=Paint.Align.CENTER; p.textSize=12f
        c.drawText(LocaleText.t("ЗАКРЫТЬ"),width/2f,top+278f,p)
    }

    private fun action(c:Canvas,x:Float,y:Float,s:String) {
        p.color=Color.argb(190,16,24,21); c.drawRoundRect(x,y,x+126f,y+49f,12f,12f,p)
        p.color=Color.WHITE;p.textSize=16f;p.textAlign=Paint.Align.CENTER;c.drawText(s,x+63f,y+31f,p)
    }
    private fun say(s:String){notice=s;noticeAt=System.currentTimeMillis()}

    private fun ensureButtonPositions() {
        for(i in buttonNames.indices) if(buttonX[i].isNaN()) {
            buttonX[i]=uiPrefs.getFloat("button_x_$i",width-150f)
            buttonY[i]=uiPrefs.getFloat("button_y_$i",height-80f-i*65f)
        }
    }
    private fun saveButtonPositions() {
        val edit=uiPrefs.edit()
        for(i in buttonNames.indices) {
            edit.putFloat("button_x_$i",buttonX[i])
            edit.putFloat("button_y_$i",buttonY[i])
        }
        edit.apply()
    }
    private fun resetButtonPositions() {
        for(i in buttonNames.indices) {
            buttonX[i]=width-150f
            buttonY[i]=height-80f-i*65f
        }
        saveButtonPositions()
        say("Interface layout reset")
    }
    private fun buttonAt(x:Float,y:Float):Int {
        ensureButtonPositions()
        for(i in buttonNames.indices.reversed()) {
            if(x>=buttonX[i] && x<=buttonX[i]+126f && y>=buttonY[i] && y<=buttonY[i]+49f) return i
        }
        return -1
    }

    private fun drawInventory(c:Canvas) {
        val l=width/2f-175f; val t=height*.24f; val r=width/2f+175f; val b=t+300f
        p.color=Color.argb(235,12,20,18); c.drawRoundRect(l,t,r,b,18f,18f,p)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=21f
        c.drawText("INVENTORY",width/2f,t+30f,p)
        p.textSize=15f; p.textAlign=Paint.Align.LEFT
        c.drawText("Wood: $wood   Stone: $stone   Metal: $metal",l+18f,t+61f,p)
        c.drawText("Sulfur: $sulfur   Berries: $food",l+18f,t+84f,p)
        c.drawText("Tool: " + when(equippedTool){"stone"->"Starter stone";"axe"->"Stone axe";"pickaxe"->"Stone pickaxe";else->"None"} + "  Weapon: " + if(weaponEquipped) "Spear" else "None",l+18f,t+108f,p)
        p.color=Color.rgb(58,91,69); c.drawRoundRect(l+14f,t+123f,r-14f,t+177f,10f,10f,p)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=16f
        c.drawText(if(hasAxe) "STONE AXE  •  TAP TO EQUIP" else "CRAFT STONE AXE  •  10 WOOD + 5 STONE",width/2f,t+156f,p)
        p.color=Color.rgb(65,78,100); c.drawRoundRect(l+14f,t+189f,r-14f,t+243f,10f,10f,p)
        p.color=Color.WHITE
        c.drawText(if(hasPickaxe) "STONE PICKAXE  •  TAP TO EQUIP" else "CRAFT STONE PICKAXE  •  8 WOOD + 8 STONE",width/2f,t+222f,p)
        p.color=Color.rgb(105,78,48); c.drawRoundRect(l+14f,t+255f,r-14f,t+289f,9f,9f,p)
        p.color=Color.WHITE; c.drawText(if(hasSpear) "SPEAR  •  TAP TO EQUIP" else "CRAFT SPEAR  •  12 WOOD + 4 STONE",width/2f,t+278f,p)
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        val i=e.actionIndex
        val id=e.getPointerId(i)
        val x=e.getX(i)
        val y=e.getY(i)
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if(uiEditMode) {
                    if(x>width-160f && y>height-420f && y<height-350f) {
                        uiEditMode=false
                        draggingButton=-1
                        dragPointerId=-1
                        saveButtonPositions()
                        say("Interface layout saved")
                    } else if(x>width-300f && x<width-160f && y>height-420f && y<height-350f) {
                        resetButtonPositions()
                    } else {
                        val hit=buttonAt(x,y)
                        if(hit>=0) {
                            draggingButton=hit
                            dragPointerId=id
                            dragOffsetX=x-buttonX[hit]
                            dragOffsetY=y-buttonY[hit]
                        }
                    }
                } else if(x>width-160f && y>height-420f && y<height-350f) {
                    uiEditMode=true
                    say("Drag buttons, then tap SAVE UI")
                } else if (buildMenuOpen) {
                    val top=height*.30f
                    if(x>=width/2f-175f && x<=width/2f+175f && y>=top+40f && y<top+40f+4*58f) {
                        val selected=((y-(top+40f))/58f).toInt().coerceIn(0,3)
                        buildStage=selected
                        buildMenuOpen=false
                        val costs=when(buildStage){0->12 to 6;1->8 to 3;2->6 to 4;else->10 to 5}
                        if(wood>=costs.first && stone>=costs.second) {
                            wood-=costs.first; stone-=costs.second
                            game.build(buildStage)
                            say(LocaleText.t(arrayOf("ФУНДАМЕНТ","СТЕНЫ","ДВЕРЬ","ПОТОЛОК")[buildStage])+" построено")
                            tones.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,110)
                        } else say("Need ${costs.first} wood + ${costs.second} stone")
                    } else buildMenuOpen=false
                } else if (inventoryOpen && x>width/2f-180f && x<width/2f+180f && y>height*.24f+115f && y<height*.24f+295f) {
                    val rel=y-(height*.24f)
                    if(rel<180f) {
                        if(hasAxe) {equippedTool=if(equippedTool=="axe") "hands" else "axe";say(if(equippedTool=="axe") "Stone axe equipped" else "Hands equipped")}
                        else if(wood>=10 && stone>=5) {wood-=10;stone-=5;hasAxe=true;equippedTool="axe";say("Stone axe crafted and equipped")}
                        else say("Need 10 wood + 5 stone")
                    } else if(rel<250f) {
                        if(hasPickaxe) {equippedTool=if(equippedTool=="pickaxe") "hands" else "pickaxe";say(if(equippedTool=="pickaxe") "Stone pickaxe equipped" else "Hands equipped")}
                        else if(wood>=8 && stone>=8) {wood-=8;stone-=8;hasPickaxe=true;equippedTool="pickaxe";say("Stone pickaxe crafted and equipped")}
                        else say("Need 8 wood + 8 stone")
                    } else {
                        if(hasSpear) {weaponEquipped=!weaponEquipped;say(if(weaponEquipped) "Spear equipped" else "Weapon put away")}
                        else if(wood>=12 && stone>=4) {wood-=12;stone-=4;hasSpear=true;weaponEquipped=true;say("Stone spear crafted")}
                        else say("Need 12 wood + 4 stone")
                    }
                } else {
                    val hit=buttonAt(x,y)
                    if(hit>=0) when(hit) {
                        0 -> when(game.gather(equippedTool)) {
                            1 -> {wood+=if(equippedTool=="axe") 4 else 1;say(if(equippedTool=="axe") "Axe: wood +4" else "Stone: wood +1")}
                            2 -> {stone+=if(equippedTool=="pickaxe") 4 else 1;say(if(equippedTool=="pickaxe") "Pickaxe: stone +4" else "Stone: stone +1")}
                            3 -> {food++;say("Berries collected")}
                            4 -> {metal+=if(equippedTool=="pickaxe") 3 else 1;say(if(equippedTool=="pickaxe") "Pickaxe: metal +3" else "Stone: metal +1")}
                            5 -> {sulfur+=if(equippedTool=="pickaxe") 3 else 1;say(if(equippedTool=="pickaxe") "Pickaxe: sulfur +3" else "Stone: sulfur +1")}
                            -1 -> say(when(equippedTool){"axe"->"Axe can only chop trees";"pickaxe"->"Pickaxe mines stone, metal and sulfur";else->"Use the spear on animals"})
                            else -> say("No resource nearby")
                        }
                        1 -> { buildMenuOpen=true; say(LocaleText.t("ВЫБЕРИ ПОСТРОЙКУ")) }
                        2 -> {if(weaponEquipped && hasSpear) {val animalHp=game.attackAnimal();if(animalHp>=0) {if(animalHp==0) {food+=2;say("Animal defeated: +2 food")} else say("Spear hit • animal HP: $animalHp")} else say("No animal in front");tones.startTone(android.media.ToneGenerator.TONE_PROP_ACK,120)} else say("Craft and equip a spear in inventory")}
                        3 -> {if(game.toggleDoor()) {say("Door opened / closed");tones.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,100)} else say("No nearby door")}
                        4 -> if(food>0) {food--;hunger=(hunger+30f).coerceAtMost(100f);thirst=(thirst+5f).coerceAtMost(100f);say("Food eaten")} else say("Find berries or hunt animals")
                        5 -> if(weaponEquipped && hasSpear) {val animalHp=game.attackAnimal();if(animalHp==0) {food+=2;say("Animal defeated: +2 food")} else if(animalHp>0) say("Spear hit • animal HP: $animalHp") else say("No animal close in front")} else say("Equip a spear to hunt")
                        6 -> inventoryOpen=!inventoryOpen
                    } else if(x<width*.43f && y>height*.48f && leftId==-1) {
                        leftId=id;originX=x;originY=y;knobX=x;knobY=y;game.setMove(0f,0f)
                    } else if(x>=width*.43f && rightId==-1) {
                        rightId=id;lookX=x;lookY=y
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for(k in 0 until e.pointerCount) {
                    val pid=e.getPointerId(k)
                    val xx=e.getX(k);val yy=e.getY(k)
                    if(uiEditMode && pid==dragPointerId && draggingButton>=0) {
                        buttonX[draggingButton]=(xx-dragOffsetX).coerceIn(0f,(width-126f).coerceAtLeast(0f))
                        buttonY[draggingButton]=(yy-dragOffsetY).coerceIn(0f,(height-49f).coerceAtLeast(0f))
                    } else if(pid==leftId) {
                        val dx=xx-originX;val dy=yy-originY
                        val len=hypot(dx,dy)
                        val scale=if(len>58f) 58f/len else 1f
                        knobX=originX+dx*scale;knobY=originY+dy*scale
                        game.setMove((dx/58f).coerceIn(-1f,1f), (-dy/58f).coerceIn(-1f,1f))
                    } else if(pid==rightId) {
                        game.look((xx-lookX)*.0042f,(yy-lookY)*.0038f)
                        lookX=xx;lookY=yy
                    }
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_POINTER_UP,MotionEvent.ACTION_CANCEL -> {
                if(id==dragPointerId || e.actionMasked==MotionEvent.ACTION_CANCEL) {
                    draggingButton=-1
                    dragPointerId=-1
                }
                if(id==leftId || e.actionMasked==MotionEvent.ACTION_CANCEL) {leftId=-1;game.setMove(0f,0f)}
                if(id==rightId || e.actionMasked==MotionEvent.ACTION_CANCEL) rightId=-1
            }
        }
        return true
    }
}

private object OxideWorld {
    fun coastRadius(a:Float):Float = 52f + sin(a*3f+.6f)*2.1f + sin(a*7f-1.1f)*.8f
    fun isLand(x:Float,z:Float):Boolean = hypot(x,z)<coastRadius(atan2(z,x))
    fun height(x:Float,z:Float):Float {
        val radius=hypot(x,z);val a=atan2(z,x)
        val ridge=1.05f*exp(-(((x-8f)*(x-8f))/300f+((z+2f)*(z+2f))/520f)) +
            .62f*exp(-(((x+26f)*(x+26f))/180f+((z-17f)*(z-17f))/240f))
        val rolling=.20f*sin(x*.11f)*cos(z*.09f)+.13f*sin((x+z)*.17f)
        val fade=((coastRadius(a)-radius)/8f).coerceIn(0f,1f)
        return (ridge+rolling+.08f)*fade
    }
    fun islandMesh():FloatArray {
        val out=ArrayList<Float>(180000);val steps=144;val extent=58f;val step=extent*2f/steps
        fun add(x:Float,z:Float){out.add(x);out.add(height(x,z));out.add(z)}
        for(iz in 0 until steps) for(ix in 0 until steps) {
            val x0=-extent+ix*step;val x1=x0+step;val z0=-extent+iz*step;val z1=z0+step
            val a=isLand(x0,z0);val b=isLand(x1,z0);val c=isLand(x1,z1);val d=isLand(x0,z1)
            if(a&&b&&c){add(x0,z0);add(x1,z0);add(x1,z1)}
            if(a&&c&&d){add(x0,z0);add(x1,z1);add(x0,z1)}
        }
        return out.toFloatArray()
    }
    fun strip(points:List<Pair<Float,Float>>,width:Float):FloatArray {
        val out=ArrayList<Float>()
        fun add(x:Float,z:Float){out.add(x);out.add(height(x,z)+.035f);out.add(z)}
        for(i in 0 until points.size-1) {
            val a=points[i];val b=points[i+1];val dx=b.first-a.first;val dz=b.second-a.second
            val len=hypot(dx,dz).coerceAtLeast(.001f);val ox=-dz/len*width*.5f;val oz=dx/len*width*.5f
            val ax=a.first+ox;val az=a.second+oz;val bx=a.first-ox;val bz=a.second-oz
            val cx=b.first-ox;val cz=b.second-oz;val dx2=b.first+ox;val dz2=b.second+oz
            add(ax,az);add(bx,bz);add(cx,cz);add(ax,az);add(cx,cz);add(dx2,dz2)
        }
        return out.toFloatArray()
    }
}

private class GameRenderer : GLSurfaceView.Renderer {
    @Volatile private var forward=0f
    @Volatile private var side=0f
    private var px=0f; private var pz=0f; private var yaw=0f; private var pitch=0f
    private val view=FloatArray(16); private val proj=FloatArray(16); private val vp=FloatArray(16); private val model=FloatArray(16); private val mvp=FloatArray(16)
    private var program=0; private var pos=0; private var color=0; private var material=0; private var modelUniform=0; private var cameraUniform=0; private var mvpUniform=0
    private val meshBuffers = java.util.IdentityHashMap<FloatArray, FloatBuffer>()
    private var last=System.nanoTime()
    private data class Node(var x:Float,var z:Float,val kind:Int,var phase:Float=0f,val species:Int=0,var hp:Int=100)
    private val nodes=ArrayList<Node>()
    private val tree=meshSphere(12,18); private val animal=meshSphere(16,22); private val trunk=meshCylinder(16); private val cube=meshCube(); private val rock=meshSphere(12,16); private val ground=OxideWorld.islandMesh(); private val ocean=meshPlane(); private val road=OxideWorld.strip(listOf(-43f to 25f,-29f to 15f,-13f to 7f,0f to 0f,15f to -9f,31f to -20f,44f to -31f),2.4f); private val river=OxideWorld.strip(listOf(-49f to -19f,-34f to -14f,-19f to -10f,-4f to -8f,12f to -3f,28f to 7f,43f to 23f),4.2f)
    init {
        val r=kotlin.random.Random(42)
        repeat(90) {
            var x:Float;var z:Float
            do { x=r.nextFloat()*90f-45f;z=r.nextFloat()*90f-45f } while(!OxideWorld.isLand(x,z)||hypot(x,z)<7f)
            nodes.add(Node(x,z,if(r.nextInt(100)<65)0 else 1))
        }
        fun addRadial(kind:Int,min:Float,max:Float,species:Int=0) {
            var x:Float;var z:Float
            do { val a=r.nextFloat()*6.28318f;val d=min+r.nextFloat()*(max-min);x=cos(a)*d;z=sin(a)*d } while(!OxideWorld.isLand(x,z))
            nodes.add(Node(x,z,kind,species=species))
        }
        repeat(28){addRadial(2,9f,38f)}
        repeat(10){addRadial(3,12f,39f,r.nextInt(3))}
        repeat(13){addRadial(4,14f,42f)}
        repeat(11){addRadial(5,16f,44f)}
    }
    fun setMove(x:Float,y:Float){side=x;forward=y}
    fun look(dx:Float,dy:Float){yaw-=dx;pitch=(pitch-dy).coerceIn(-.72f,.72f)}
    fun gather(tool:String="stone"):Int = synchronized(nodes) {
        val target=nodes.asSequence()
            .filter { (it.kind in 0..2 || it.kind in 4..5) && hypot(it.x-px,it.z-pz)<3.8f }
            .minByOrNull { hypot(it.x-px,it.z-pz) } ?: return@synchronized 0
        val allowed=when(tool) {
            "stone" -> target.kind in listOf(0,1,2,4,5)
            "axe" -> target.kind==0
            "pickaxe" -> target.kind in listOf(1,4,5)
            else -> false
        }
        if(!allowed) return@synchronized -1
        nodes.remove(target)
        when(target.kind) {
            0 -> 1
            1 -> 2
            2 -> 3
            4 -> 4
            5 -> 5
            else -> 0
        }
    }
    fun attackAnimal():Int = synchronized(nodes) {
        val fx=-sin(yaw); val fz=-cos(yaw)
        val target=nodes.filter{it.kind==3}.map{n ->
            val dx=n.x-px; val dz=n.z-pz
            Triple(n,hypot(dx,dz),(dx*fx+dz*fz)/hypot(dx,dz).coerceAtLeast(.01f))
        }.filter{it.second<4.2f && it.third>.2f}.minByOrNull{it.second} ?: return@synchronized -1
        target.first.hp=(target.first.hp-35).coerceAtLeast(0)
        val remaining=target.first.hp
        if(remaining==0) nodes.remove(target.first)
        remaining
    }
    private data class Structure(val x:Float,val z:Float,val kind:Int,val rotation:Float,var open:Boolean=false)
    private val structures=ArrayList<Structure>()
    fun build(stage:Int):Boolean {
        val step=4f
        val rawX=px-sin(yaw)*2.8f
        val rawZ=pz-cos(yaw)*2.8f
        val x=round(rawX/step)*step
        val z=round(rawZ/step)*step
        val rotation=(round(yaw/(Math.PI.toFloat()/2f))*(Math.PI.toFloat()/2f))
        synchronized(structures) {
            if(stage==0 && structures.any { it.kind==0 && hypot(it.x-x,it.z-z)<.5f }) return false
            structures.add(Structure(x,z,stage,rotation))
        }
        return true
    }
    private fun pieceX(st:Structure,x:Float,z:Float)=st.x+x*cos(st.rotation)+z*sin(st.rotation)
    private fun pieceZ(st:Structure,x:Float,z:Float)=st.z-x*sin(st.rotation)+z*cos(st.rotation)
    private fun drawPiece(st:Structure,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float) {
        draw(cube,pieceX(st,x,z),y,pieceZ(st,x,z),sx,sy,sz,r,g,b,1)
    }
    fun toggleDoor():Boolean = synchronized(structures) { val d=structures.filter{it.kind==2}.minByOrNull{hypot(it.x-px,it.z-pz)} ?: return@synchronized false; if(hypot(d.x-px,d.z-pz)>5f)return@synchronized false; d.open=!d.open; true }
    fun attack():Boolean = synchronized(nodes) { val fx=-sin(yaw); val fz=-cos(yaw); val n=nodes.filter{it.kind==3}.minByOrNull{hypot(it.x-px,it.z-pz)} ?: return@synchronized false; val dx=n.x-px;val dz=n.z-pz; if(hypot(dx,dz)>3.4f || (dx*fx+dz*fz)/hypot(dx,dz).coerceAtLeast(.01f)<.2f)return@synchronized false; nodes.remove(n); true }
    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?){
        GLES20.glClearColor(.48f,.68f,.78f,1f);GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val vs="attribute vec3 aPos; uniform mat4 uMVP; uniform mat4 uModel; varying vec3 vWorld; varying vec3 vLocal; void main(){vec4 w=uModel*vec4(aPos,1.0);vWorld=w.xyz;vLocal=aPos;gl_Position=uMVP*vec4(aPos,1.0);}"
        val fs="""
            precision mediump float;
            uniform vec4 uColor;
            uniform int uMaterial;
            uniform vec3 uCamera;
            varying vec3 vWorld;
            varying vec3 vLocal;

            float hash2(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }
            float hash3(vec3 p) {
                p = fract(p * 0.1031);
                p += dot(p, p.yzx + 33.33);
                return fract((p.x + p.y) * p.z);
            }
            float noise2(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash2(i), hash2(i + vec2(1.0,0.0)), f.x),
                           mix(hash2(i + vec2(0.0,1.0)), hash2(i + vec2(1.0,1.0)), f.x), f.y);
            }
            float noise3(vec3 p) {
                vec3 i = floor(p);
                vec3 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                float a = mix(hash3(i), hash3(i + vec3(1.0,0.0,0.0)), f.x);
                float b = mix(hash3(i + vec3(0.0,1.0,0.0)), hash3(i + vec3(1.0,1.0,0.0)), f.x);
                float c = mix(hash3(i + vec3(0.0,0.0,1.0)), hash3(i + vec3(1.0,0.0,1.0)), f.x);
                float d = mix(hash3(i + vec3(0.0,1.0,1.0)), hash3(i + vec3(1.0,1.0,1.0)), f.x);
                return mix(mix(a,b,f.y), mix(c,d,f.y), f.z);
            }
            float fbm(vec3 p) {
                float v = 0.0;
                v += noise3(p) * 0.57;
                v += noise3(p * 2.03) * 0.27;
                v += noise3(p * 4.11) * 0.11;
                v += noise3(p * 8.17) * 0.05;
                return v;
            }
            void main() {
                if (uMaterial == 4) {
                    float radius = length(vLocal.xz);
                    float softEdge = 1.0 - smoothstep(0.08, 1.0, radius);
                    float core = 1.0 - smoothstep(0.0, 0.58, radius);
                    float alpha = (softEdge * 0.15 + core * 0.055) * uColor.a;
                    gl_FragColor = vec4(0.012, 0.018, 0.012, alpha);
                    return;
                }
                vec3 p = vWorld;
                vec3 c = uColor.rgb;
                float broad = noise3(p * 1.15);
                float medium = fbm(p * 3.2);
                float fine = noise3(p * 24.0);

                if (uMaterial == 6) {
                    float wave=noise2(p.xz*.16+vec2(p.y*.3,p.y*.2));
                    c=mix(c*vec3(.48,.78,.88),c*vec3(.72,1.08,1.16),wave);
                    c*=.88+noise2(p.xz*.72)*.16;
                } else if (uMaterial == 8) {
                    float ripple=noise2(p.xz*.42+vec2(p.y*.5,-p.y*.25));
                    c=mix(c*vec3(.55,.82,.92),c*vec3(.82,1.12,1.18),ripple);
                } else if (uMaterial == 7) {
                    float dust=noise2(p.xz*2.2);
                    float pebble=noise2(p.xz*18.0);
                    c*=.72+dust*.30+pebble*.12;
                    c*=vec3(1.12,.91,.69);
                } else if (uMaterial == 0) {
                    vec2 xz = p.xz;
                    float patch = noise2(xz * 0.48);
                    float soil = noise2(xz * 2.8);
                    float grass = noise2(xz * 18.0);
                    float blades = noise2(vec2(xz.x * 47.0 + noise2(xz*3.0), xz.y * 13.0));
                    vec3 lush = c * vec3(0.72, 1.12, 0.68);
                    vec3 dry = c * vec3(1.22, 0.91, 0.58);
                    vec3 dirt = c * vec3(0.53, 0.43, 0.29);
                    c = mix(dirt, lush, smoothstep(0.28, 0.68, patch));
                    c = mix(c, dry, smoothstep(0.56, 0.82, soil) * 0.42);
                    c *= 0.82 + grass * 0.22 + blades * 0.12;
                    float fleck = step(0.84, noise2(xz * 85.0));
                    c = mix(c, c * vec3(0.62,0.72,0.48), fleck * 0.22);
                    float coastBand=smoothstep(43.0,52.0,length(xz));
                    c=mix(c,vec3(.57,.49,.34),coastBand*.82);
                } else if (uMaterial == 1) {
                    float rings = sin(p.y * 42.0 + noise2(p.xz*7.0)*3.0);
                    float grain = noise2(vec2(p.x*19.0 + noise2(p.zy*4.0), p.y*3.5));
                    float cracks = smoothstep(0.72,0.91,noise2(vec2(p.x*31.0,p.y*5.0)));
                    c *= 0.68 + grain*0.42 + rings*0.055;
                    c *= 1.0 - cracks*0.24;
                    c *= vec3(1.12,0.88,0.66);
                } else if (uMaterial == 2) {
                    float leafNoise = fbm(p * 7.5);
                    float clusters = noise3(p * 15.0);
                    float shadowPockets = smoothstep(0.42,0.72,noise3(p*5.0));
                    c *= 0.57 + leafNoise*0.75 + clusters*0.22;
                    c = mix(c*vec3(0.55,0.68,0.48),c,shadowPockets);
                    float highlights = smoothstep(0.76,0.94,noise3(p*31.0));
                    c += vec3(0.035,0.075,0.025)*highlights;
                } else if (uMaterial == 3) {
                    float stone = fbm(p * 10.0);
                    float pores = noise3(p * 42.0);
                    float pits = smoothstep(0.68,0.9,pores);
                    float veins = sin((p.x+p.y*0.72+p.z*0.83)*17.0 + medium*5.0);
                    c *= 0.62 + stone*0.72 + veins*0.045;
                    c *= 1.0 - pits*0.26;
                    c *= vec3(1.04,1.02,0.97);
                } else {
                    c *= 0.78 + fine*0.32 + broad*0.12;
                }

                vec3 lightDir = normalize(vec3(-0.42, 0.88, 0.30));
                float sun = 0.82 + 0.18 * max(0.0, lightDir.y);
                float verticalShade = 0.88 + 0.12 * clamp(p.y*0.22 + 0.5,0.0,1.0);
                float ambientVariation = 0.94 + 0.06 * noise3(p * 1.7);
                c *= sun * verticalShade * ambientVariation;
                float d = distance(vWorld,uCamera);
                float fog = smoothstep(48.0,112.0,d);
                vec3 fogColor = vec3(0.60,0.72,0.70);
                c = mix(c,fogColor,fog);
                gl_FragColor = vec4(c,1.0);
            }
        """.trimIndent()
        program=GLES20.glCreateProgram()
        val v=shader(GLES20.GL_VERTEX_SHADER,vs);val f=shader(GLES20.GL_FRAGMENT_SHADER,fs)
        GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program)
        pos=GLES20.glGetAttribLocation(program,"aPos");color=GLES20.glGetUniformLocation(program,"uColor");material=GLES20.glGetUniformLocation(program,"uMaterial");modelUniform=GLES20.glGetUniformLocation(program,"uModel");cameraUniform=GLES20.glGetUniformLocation(program,"uCamera");mvpUniform=GLES20.glGetUniformLocation(program,"uMVP")
    }
    private fun shader(type:Int,src:String):Int{val s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s}
    override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(proj,0,70f,w.toFloat()/h.coerceAtLeast(1),.1f,140f)}
    override fun onDrawFrame(gl:GL10?){
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val now=System.nanoTime();val dt=((now-last)/1e9).toFloat().coerceIn(0f,.05f);last=now
        val speed=5.0f
        px+=( -sin(yaw)*forward + cos(yaw)*side)*speed*dt
        pz+=( -cos(yaw)*forward - sin(yaw)*side)*speed*dt
        val eyeX=px;val eyeY=1.65f;val eyeZ=pz
        val dirX=-sin(yaw)*cos(pitch);val dirY=sin(pitch);val dirZ=-cos(yaw)*cos(pitch)
        Matrix.setLookAtM(view,0,eyeX,eyeY,eyeZ,eyeX+dirX,eyeY+dirY,eyeZ+dirZ,0f,1f,0f)
        Matrix.multiplyMM(vp,0,proj,0,view,0)
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(cameraUniform,px,eyeY,pz)
        draw(ocean,0f,-.48f,0f,150f,1f,150f,.10f,.31f,.40f,6)
        draw(ground,0f,0f,0f,1f,1f,1f,.30f,.42f,.24f,0)
        draw(river,0f,0f,0f,1f,1f,1f,.08f,.30f,.39f,8)
        draw(road,0f,0f,0f,1f,1f,1f,.34f,.25f,.15f,7)
        // Rust-like landmarks: industrial yard, radio mast and coastal depot.
        draw(cube,24f,1.35f,-23f,8f,2.7f,6f,.34f,.37f,.34f,1)
        draw(cube,24f,2.82f,-23f,8.2f,.22f,6.2f,.22f,.25f,.24f,1)
        draw(cube,19f,.85f,-18f,2.2f,1.7f,1.8f,.42f,.34f,.22f,1)
        draw(trunk,-29f,3.2f,20f,.22f,6.4f,.22f,.42f,.43f,.40f,1)
        draw(trunk,-29f,6.4f,20f,2.2f,.16f,.16f,.48f,.49f,.45f,1)
        draw(cube,-36f,.85f,-29f,7f,1.7f,4.5f,.39f,.35f,.27f,1)
        draw(cube,-36f,1.8f,-29f,7.3f,.2f,4.8f,.25f,.28f,.27f,1)
        val visibleNodes = synchronized(nodes) { nodes.toList() }
        // Soft contact shadows: layered radial falloff keeps every object grounded.
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        var shadowCount=0
        for(n in visibleNodes) {
            val distance=hypot(n.x-px,n.z-pz)
            if(distance>24f || shadowCount>=28) continue
            shadowCount++
            when(n.kind) {
                0 -> draw(rock,n.x+.34f,-.052f,n.z+.24f,2.25f,.018f,1.72f,1f,1f,1f,4)
                1 -> draw(rock,n.x+.24f,-.052f,n.z+.18f,1.95f,.018f,1.62f,1f,1f,1f,4)
                2 -> draw(rock,n.x+.20f,-.052f,n.z+.14f,1.55f,.016f,1.28f,1f,1f,1f,4)
                3,4,5 -> draw(rock,n.x+.12f,-.052f,n.z+.10f,1.18f,.014f,.82f,1f,1f,1f,4)
            }
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        for(n in visibleNodes){
            if(hypot(n.x-px,n.z-pz)>48f)continue
            when(n.kind) {
                0 -> {
                    val distance=hypot(n.x-px,n.z-pz)
                    draw(trunk,n.x,.98f,n.z,.34f,1.95f,.34f,.32f,.18f,.09f,1)
                    draw(tree,n.x,2.05f,n.z,1.65f,2.05f,1.55f,.075f,.25f,.085f,2)
                    if(distance<24f) {
                        draw(tree,n.x-.48f,1.92f,n.z+.16f,1.05f,1.42f,1.02f,.09f,.31f,.10f,2)
                        draw(tree,n.x+.48f,2.05f,n.z-.12f,1.08f,1.52f,1.06f,.10f,.34f,.11f,2)
                        draw(tree,n.x,2.78f,n.z,.92f,1.35f,.92f,.16f,.40f,.13f,2)
                    }
                }
                1 -> draw(rock,n.x,.52f,n.z,1.48f,1.02f,1.32f,.39f,.41f,.38f,3)
                4 -> draw(rock,n.x,.48f,n.z,1.25f,.85f,1.10f,.48f,.50f,.53f,3)
                5 -> draw(rock,n.x,.48f,n.z,1.20f,.82f,1.08f,.83f,.68f,.24f,3)
                2 -> {
                    draw(tree,n.x,.48f,n.z,1.12f,.78f,1.12f,.13f,.34f,.12f,2)
                    draw(cube,n.x-.22f,.48f,n.z-.18f,.13f,.13f,.13f,.9f,.04f,.07f)
                    draw(cube,n.x+.18f,.52f,n.z+.12f,.13f,.13f,.13f,.95f,.08f,.1f)
                    draw(cube,n.x-.05f,.57f,n.z+.28f,.12f,.12f,.12f,.95f,.1f,.12f)
                }
                3 -> {
                    n.phase += dt
                    n.x += sin(n.phase*.42f)*dt*.16f
                    n.z += cos(n.phase*.31f)*dt*.14f
                    val bob=sin(n.phase*2.6f)*.025f
                    val animalDistance=hypot(n.x-px,n.z-pz)
                    if(animalDistance<16f) drawAnimal(n,bob) else {
                        val deer=n.species==0
                        val boar=n.species==1
                        val cr=if(deer) .48f else if(boar) .34f else .34f
                        val cg=if(deer) .29f else if(boar) .22f else .34f
                        val cb=if(deer) .15f else if(boar) .12f else .31f
                        draw(animal,n.x,.86f+bob,n.z,.94f,.42f,.58f,cr,cg,cb)
                        draw(animal,n.x,.12f,n.z,.34f,.22f,.30f,cr*.8f,cg*.8f,cb*.8f)
                    }
                    if(animalDistance<18f) {
                        draw(cube,n.x,2.12f,n.z,.92f,.075f,.10f,.34f,.08f,.07f)
                        val ratio=n.hp/100f
                        if(ratio>0f) draw(cube,n.x-.46f*(1f-ratio),2.13f,n.z-.012f,.92f*ratio,.055f,.115f,.16f,.78f,.18f)
                    }
                }
            }
        }
        val built=synchronized(structures){structures.toList()}
        for(st in built) when(st.kind) {
            0 -> drawPiece(st,0f,-.12f,0f,4f,.24f,4f,.43f,.31f,.19f)
            1 -> {
                drawPiece(st,0f,1.15f,2f,4f,2.3f,.22f,.39f,.30f,.19f)
                drawPiece(st,-2f,1.15f,0f,.22f,2.3f,4f,.39f,.30f,.19f)
                drawPiece(st,2f,1.15f,0f,.22f,2.3f,4f,.39f,.30f,.19f)
            }
            2 -> { val dx=if(st.open) 1.35f else 0f; val dz=if(st.open) -.7f else 0f; drawPiece(st,dx,1.05f,-2f+dz,1.15f,2.1f,.16f,.34f,.22f,.12f) }
            3 -> drawPiece(st,0f,2.38f,0f,4.15f,.22f,4.15f,.39f,.30f,.19f)
        }
        // A small fixed set of distant hills; avoid dozens of redundant draw calls each frame.
        draw(tree,-96f,-.4f,-72f,18f,7f,18f,.25f,.42f,.24f)
        draw(tree,96f,-.4f,-72f,18f,7f,18f,.25f,.42f,.24f)
        draw(tree,-96f,-.4f,72f,18f,7f,18f,.25f,.42f,.24f)
        draw(tree,96f,-.4f,72f,18f,7f,18f,.25f,.42f,.24f)
        draw(tree,0f,-.4f,-112f,22f,8f,16f,.25f,.42f,.24f)
        draw(tree,0f,-.4f,112f,22f,8f,16f,.25f,.42f,.24f)
    }
    private fun drawAnimal(n:Node,bob:Float) {
        val x=n.x; val z=n.z
        val deer=n.species==0
        val boar=n.species==1
        val bodyR=if(deer) .48f else if(boar) .34f else .34f
        val bodyG=if(deer) .29f else if(boar) .22f else .34f
        val bodyB=if(deer) .15f else if(boar) .12f else .31f
        val bodyY=if(boar) .78f else .88f
        val bodyH=if(boar) .43f else .39f
        // Smooth torso, chest and shoulder masses
        draw(animal,x,bodyY+bob,z,.94f,bodyH,if(boar) .55f else .43f,bodyR,bodyG,bodyB)
        draw(animal,x,bodyY-.06f+bob,z-.27f,.48f,.43f,.43f,bodyR*1.08f,bodyG*1.04f,bodyB*1.02f)
        // Raised neck and head, facing forward (-Z)
        val headX=x; val headY=(if(boar) 1.08f else 1.32f)+bob; val headZ=z-.48f
        draw(animal,x,1.08f+bob,z-.34f,.34f,.48f,.34f,bodyR*1.06f,bodyG*1.04f,bodyB*1.02f)
        draw(animal,headX,headY,headZ,if(boar) .34f else .27f,if(boar) .29f else .31f,.30f,bodyR*1.08f,bodyG*1.04f,bodyB*1.02f)
        // Muzzle / nose
        draw(animal,x,headY-.09f,headZ-.18f,if(boar) .25f else .17f,.15f,.19f,if(boar) .25f else .29f,if(boar) .16f else .19f,if(boar) .11f else .13f)
        draw(animal,x,headY-.075f,headZ-.275f,.10f,.075f,.045f,.09f,.07f,.055f)
        // Ears and visible eyes
        val earY=headY+.20f
        draw(animal,x-.17f,earY,headZ+.015f,.10f,.23f,.09f,bodyR*.82f,bodyG*.78f,bodyB*.75f)
        draw(animal,x+.17f,earY,headZ+.015f,.10f,.23f,.09f,bodyR*.82f,bodyG*.78f,bodyB*.75f)
        for(side in listOf(-1f,1f)) {
            draw(animal,x+side*.115f,headY+.025f,headZ-.135f,.045f,.052f,.035f,.035f,.025f,.018f)
            if(boar) draw(animal,x+side*.16f,headY-.12f,headZ-.12f,.055f,.11f,.07f,.88f,.78f,.55f)
        }
        // Four tapered-looking legs built from smooth ellipsoids; opposite legs alternate while walking
        for((index,dx) in listOf(-.29f,.29f).withIndex()) for((j,dz) in listOf(-.23f,.23f).withIndex()) {
            val swing=sin(n.phase*5f+(index+j)*Math.PI.toFloat())*.075f
            val legX=x+dx
            val legZ=z+dz+swing
            val legTop=bodyY-.17f+bob
            val legBottom=if(boar) .20f else .18f
            draw(animal,legX,(legTop+legBottom)*.5f,legZ,.115f,legTop-legBottom,.12f,
                bodyR*.78f,bodyG*.76f,bodyB*.72f)
            draw(animal,legX,legBottom,legZ-.025f,.14f,.10f,.17f,.12f,.095f,.07f)
        }
        // Species silhouettes: deer antlers, boar tusks, or a bushy wolf tail
        if(deer) {
            for(side in listOf(-1f,1f)) {
                draw(animal,x+side*.105f,headY+.34f,headZ+.02f,.055f,.27f,.055f,.34f,.23f,.12f)
                draw(animal,x+side*.18f,headY+.43f,headZ+.02f,.045f,.16f,.045f,.36f,.25f,.13f)
                draw(animal,x+side*.23f,headY+.49f,headZ+.02f,.04f,.10f,.04f,.38f,.27f,.14f)
            }
        } else if(boar) {
            draw(animal,x,bodyY+.08f+bob,z+.34f,.25f,.22f,.30f,bodyR*.86f,bodyG*.82f,bodyB*.8f)
        } else {
            draw(animal,x,bodyY+.12f+bob,z+.43f,.20f,.19f,.43f,.28f,.29f,.27f)
            draw(animal,x,bodyY+.24f+bob,z+.72f,.13f,.13f,.23f,.30f,.31f,.29f)
        }
    }

    private fun draw(mesh:FloatArray,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float,mat:Int=0){
        val groundedY=if(mesh===tree || mesh===trunk || mesh===rock || mesh===animal) y+OxideWorld.height(x,z) else y
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,groundedY,z);Matrix.scaleM(model,0,sx,sy,sz);Matrix.multiplyMM(mvp,0,vp,0,model,0)
        var buf=meshBuffers[mesh];if(buf==null){buf=ByteBuffer.allocateDirect(mesh.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();buf.put(mesh).position(0);meshBuffers[mesh]=buf}
        GLES20.glUniformMatrix4fv(mvpUniform,1,false,mvp,0)
        GLES20.glUniform4f(color,r,g,b,if(mat==4) 1f else 1f);GLES20.glUniform1i(material,mat);GLES20.glUniformMatrix4fv(modelUniform,1,false,model,0);GLES20.glEnableVertexAttribArray(pos);GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,buf);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.size/3);GLES20.glDisableVertexAttribArray(pos)
    }
    companion object {
        private fun meshPlane():FloatArray {val s=1f;return floatArrayOf(-s,0f,-s,s,0f,-s,s,0f,s,-s,0f,-s,s,0f,s,-s,0f,s)}
        private fun meshCube():FloatArray {
            val a=floatArrayOf(-.5f,-.5f,-.5f,.5f,-.5f,-.5f,.5f,.5f,-.5f,-.5f,-.5f,-.5f,.5f,.5f,-.5f,-.5f,.5f,-.5f)
            val b=floatArrayOf(-.5f,-.5f,.5f,.5f,-.5f,.5f,.5f,.5f,.5f,-.5f,-.5f,.5f,.5f,.5f,.5f,-.5f,.5f,.5f)
            val c=floatArrayOf(-.5f,-.5f,-.5f,-.5f,.5f,-.5f,-.5f,.5f,.5f,-.5f,-.5f,-.5f,-.5f,.5f,.5f,-.5f,-.5f,.5f)
            val d=floatArrayOf(.5f,-.5f,-.5f,.5f,.5f,-.5f,.5f,.5f,.5f,.5f,-.5f,-.5f,.5f,.5f,.5f,.5f,-.5f,.5f)
            val e=floatArrayOf(-.5f,.5f,-.5f,.5f,.5f,-.5f,.5f,.5f,.5f,-.5f,.5f,-.5f,.5f,.5f,.5f,-.5f,.5f,.5f)
            val f=floatArrayOf(-.5f,-.5f,-.5f,.5f,-.5f,-.5f,.5f,-.5f,.5f,-.5f,-.5f,-.5f,.5f,-.5f,.5f,-.5f,-.5f,.5f)
            return a+b+c+d+e+f
        }
        private fun meshPyramid():FloatArray {
            val v=ArrayList<Float>();val base=arrayOf(floatArrayOf(-.5f,0f,-.5f),floatArrayOf(.5f,0f,-.5f),floatArrayOf(.5f,0f,.5f),floatArrayOf(-.5f,0f,.5f));val top=floatArrayOf(0f,1f,0f)
            for(i in 0..3){val q=base[i];val n=base[(i+1)%4];for(p in arrayOf(q,n,top))for(t in p)v.add(t)}
            return v.toFloatArray()
        }
        private fun meshSphere(rings:Int,slices:Int):FloatArray {
            val out=ArrayList<Float>()
            for(y in 0 until rings) {
                val v0=-Math.PI/2.0+Math.PI*y/rings
                val v1=-Math.PI/2.0+Math.PI*(y+1)/rings
                for(x in 0 until slices) {
                    val u0=2.0*Math.PI*x/slices; val u1=2.0*Math.PI*(x+1)/slices
                    fun point(v:Double,u:Double)=floatArrayOf((cos(v)*cos(u)).toFloat(),sin(v).toFloat(),(cos(v)*sin(u)).toFloat())
                    val a=point(v0,u0); val b=point(v0,u1); val c=point(v1,u1); val d=point(v1,u0)
                    for(p in arrayOf(a,b,c,a,c,d)) for(t in p) out.add(t)
                }
            }
            return out.toFloatArray()
        }
        private fun meshCylinder(slices:Int):FloatArray {
            val out=ArrayList<Float>()
            for(i in 0 until slices) {
                val a=2.0*Math.PI*i/slices; val b=2.0*Math.PI*(i+1)/slices
                val p0=floatArrayOf((cos(a)*.5).toFloat(),-.5f,(sin(a)*.5).toFloat())
                val p1=floatArrayOf((cos(b)*.5).toFloat(),-.5f,(sin(b)*.5).toFloat())
                val p2=floatArrayOf((cos(b)*.5).toFloat(),.5f,(sin(b)*.5).toFloat())
                val p3=floatArrayOf((cos(a)*.5).toFloat(),.5f,(sin(a)*.5).toFloat())
                for(p in arrayOf(p0,p1,p2,p0,p2,p3)) for(t in p) out.add(t)
            }
            return out.toFloatArray()
        }
        private fun meshRock():FloatArray {
            val v=ArrayList<Float>();val top=floatArrayOf(0f,.5f,0f)
            val ring=arrayOf(floatArrayOf(-.5f,0f,-.4f),floatArrayOf(.4f,0f,-.5f),floatArrayOf(.5f,0f,.35f),floatArrayOf(-.4f,0f,.5f))
            for(i in 0..3){for(p in arrayOf(top,ring[i],ring[(i+1)%4]))for(t in p)v.add(t)}
            return v.toFloatArray()
        }
    }
}