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
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        showServerLobby()
    }

    private fun showServerLobby() {
        val bg = android.graphics.drawable.GradientDrawable().apply {
            colors = intArrayOf(Color.rgb(24, 43, 34), Color.rgb(9, 17, 15))
            orientation = android.graphics.drawable.GradientDrawable.Orientation.TL_BR
        }
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(28, 18, 28, 18)
            background = bg
        }
        val title = android.widget.TextView(this).apply {
            text = "WILDLAND  SURVIVAL"
            setTextColor(Color.WHITE); textSize = 27f; typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(title)
        val subtitle = android.widget.TextView(this).apply {
            text = "ВЫБОР СЕРВЕРА  •  ТЕСТОВЫЙ РЕЖИМ"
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
    private var hasAxe = false
    private var hasPickaxe = false
    private var equippedTool = "hands"
    private var inventoryOpen = false
    private var uiEditMode = false
    private var draggingButton = -1
    private var dragPointerId = -1
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    private val buttonX = FloatArray(5) { Float.NaN }
    private val buttonY = FloatArray(5) { Float.NaN }
    private val buttonNames = arrayOf("GATHER", "BUILD", "EAT", "HUNT", "INVENTORY")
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
        c.drawText("♥ " + hp + "   WOOD " + wood + "   STONE " + stone,32f,48f,p)
        p.textSize=14f; p.color=Color.rgb(240,210,120)
        c.drawText("FOOD " + food + "   HUNGER " + hunger.toInt() + "   WATER " + thirst.toInt(),32f,76f,p)

        val cx = if (leftId == -1) 92f else originX
        val cy = if (leftId == -1) height-105f else originY
        p.color=Color.argb(105,255,255,255); c.drawCircle(cx,cy,60f,p)
        p.color=Color.argb(190,230,230,220)
        c.drawCircle(if(leftId == -1) cx else knobX,if(leftId == -1) cy else knobY,23f,p)

        ensureButtonPositions()
        for (i in buttonNames.indices) {
            action(c,buttonX[i],buttonY[i],buttonNames[i])
            if (uiEditMode) {
                p.style=Paint.Style.STROKE; p.strokeWidth=3f; p.color=Color.rgb(245,205,90)
                c.drawRoundRect(buttonX[i],buttonY[i],buttonX[i]+126f,buttonY[i]+49f,12f,12f,p)
                p.style=Paint.Style.FILL
            }
        }
        action(c,width-150f,height-405f,if(uiEditMode) "SAVE UI" else "EDIT UI")
        if(uiEditMode) {
            action(c,width-290f,height-405f,"RESET")
            p.color=Color.WHITE;p.textAlign=Paint.Align.CENTER;p.textSize=16f
            c.drawText("DRAG BUTTONS TO MOVE",width/2f,height*.16f,p)
        }
        if (inventoryOpen) drawInventory(c)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=17f
        if(now-noticeAt<2300L) c.drawText(notice,width/2f,height*.18f,p)
        p.color=Color.argb(150,255,255,255); p.strokeWidth=3f
        c.drawLine(width*.68f,height*.48f,width*.72f,height*.48f,p)
        c.drawLine(width*.70f,height*.46f,width*.70f,height*.50f,p)
        postInvalidateOnAnimation()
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
        val l=width/2f-175f; val t=height*.24f; val r=width/2f+175f; val b=t+245f
        p.color=Color.argb(235,12,20,18); c.drawRoundRect(l,t,r,b,18f,18f,p)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=21f
        c.drawText("INVENTORY",width/2f,t+30f,p)
        p.textSize=15f; p.textAlign=Paint.Align.LEFT
        c.drawText("Wood: $wood     Stone: $stone     Berries: $food",l+18f,t+61f,p)
        c.drawText("Equipped: " + when(equippedTool){"axe"->"Stone axe";"pickaxe"->"Stone pickaxe";else->"Hands"},l+18f,t+88f,p)
        p.color=Color.rgb(58,91,69); c.drawRoundRect(l+14f,t+103f,r-14f,t+157f,10f,10f,p)
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=16f
        c.drawText(if(hasAxe) "STONE AXE  •  TAP TO EQUIP" else "CRAFT STONE AXE  •  10 WOOD + 5 STONE",width/2f,t+136f,p)
        p.color=Color.rgb(65,78,100); c.drawRoundRect(l+14f,t+169f,r-14f,t+223f,10f,10f,p)
        p.color=Color.WHITE
        c.drawText(if(hasPickaxe) "STONE PICKAXE  •  TAP TO EQUIP" else "CRAFT STONE PICKAXE  •  8 WOOD + 8 STONE",width/2f,t+202f,p)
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
                } else if (inventoryOpen && x>width/2f-180f && x<width/2f+180f && y>height*.24f+95f && y<height*.24f+235f) {
                    val rel=y-(height*.24f)
                    if(rel<160f) {
                        if(hasAxe) {equippedTool=if(equippedTool=="axe") "hands" else "axe";say(if(equippedTool=="axe") "Stone axe equipped" else "Hands equipped")}
                        else if(wood>=10 && stone>=5) {wood-=10;stone-=5;hasAxe=true;equippedTool="axe";say("Stone axe crafted and equipped")}
                        else say("Need 10 wood + 5 stone")
                    } else {
                        if(hasPickaxe) {equippedTool=if(equippedTool=="pickaxe") "hands" else "pickaxe";say(if(equippedTool=="pickaxe") "Stone pickaxe equipped" else "Hands equipped")}
                        else if(wood>=8 && stone>=8) {wood-=8;stone-=8;hasPickaxe=true;equippedTool="pickaxe";say("Stone pickaxe crafted and equipped")}
                        else say("Need 8 wood + 8 stone")
                    }
                } else {
                    val hit=buttonAt(x,y)
                    if(hit>=0) when(hit) {
                        0 -> when(game.gather(equippedTool)) {
                            1 -> {wood+=if(equippedTool=="axe") 4 else 2;say(if(equippedTool=="axe") "Wood collected: +4" else "Wood collected: +2")}
                            2 -> {stone+=if(equippedTool=="pickaxe") 4 else 2;say(if(equippedTool=="pickaxe") "Stone collected: +4" else "Stone collected: +2")}
                            3 -> {food++;say("Berries collected")}
                            else -> say("No resource nearby")
                        }
                        1 -> if(wood>=8 && stone>=4) {wood-=8;stone-=4;game.build();say("Foundation placed")} else say("Need 8 wood + 4 stone")
                        2 -> if(food>0) {food--;hunger=(hunger+30f).coerceAtMost(100f);thirst=(thirst+5f).coerceAtMost(100f);say("Food eaten")} else say("Find berries or hunt animals")
                        3 -> if(game.hunt()) {food+=2;say("Animal hunted: +2 food")} else say("No animal close in front")
                        4 -> inventoryOpen=!inventoryOpen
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

private class GameRenderer : GLSurfaceView.Renderer {
    @Volatile private var forward=0f
    @Volatile private var side=0f
    private var px=0f; private var pz=0f; private var yaw=0f; private var pitch=0f
    private val view=FloatArray(16); private val proj=FloatArray(16); private val vp=FloatArray(16); private val model=FloatArray(16); private val mvp=FloatArray(16)
    private var program=0; private var pos=0; private var color=0; private var material=0; private var modelUniform=0; private var cameraUniform=0
    private val meshBuffers = java.util.IdentityHashMap<FloatArray, FloatBuffer>()
    private var last=System.nanoTime()
    private data class Node(var x:Float,var z:Float,val kind:Int,var phase:Float=0f)
    private val nodes=ArrayList<Node>()
    private val tree=meshPyramid(); private val cube=meshCube(); private val rock=meshRock(); private val ground=meshPlane()
    init {
        val r=kotlin.random.Random(42)
        repeat(90){ val x=r.nextFloat()*90f-45f; val z=r.nextFloat()*90f-45f; if(hypot(x,z)>7f)nodes.add(Node(x,z,if(r.nextInt(100)<65)0 else 1)) }
        repeat(28){ val a=r.nextFloat()*6.28318f; val d=9f+r.nextFloat()*38f; nodes.add(Node(cos(a)*d,sin(a)*d,2)) }
        repeat(10){ val a=r.nextFloat()*6.28318f; val d=12f+r.nextFloat()*35f; nodes.add(Node(cos(a)*d,sin(a)*d,3)) }
    }
    fun setMove(x:Float,y:Float){side=x;forward=y}
    fun look(dx:Float,dy:Float){yaw-=dx;pitch=(pitch-dy).coerceIn(-.72f,.72f)}
    fun gather(tool:String="hands"):Int = synchronized(nodes) {
        val target=nodes.asSequence()
            .filter { it.kind in 0..2 && hypot(it.x-px,it.z-pz)<3.8f }
            .minByOrNull { hypot(it.x-px,it.z-pz) } ?: return@synchronized 0
        nodes.remove(target)
        when(target.kind) {
            0 -> 1 // дерево: дерево
            1 -> 2 // камень: камень
            2 -> 3 // куст: ягоды
            else -> 0
        }
    }
    fun hunt():Boolean = synchronized(nodes) {
        val fx=-sin(yaw); val fz=-cos(yaw)
        val target=nodes.filter{it.kind==3}.map{n ->
            val dx=n.x-px; val dz=n.z-pz
            Triple(n,hypot(dx,dz),(dx*fx+dz*fz)/hypot(dx,dz).coerceAtLeast(.01f))
        }.filter{it.second<5f && it.third>.3f}.minByOrNull{it.second} ?: return@synchronized false
        nodes.remove(target.first)
        true
    }
    fun build():Boolean= true
    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?){
        GLES20.glClearColor(.48f,.68f,.78f,1f);GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val vs="attribute vec3 aPos; uniform mat4 uMVP; uniform mat4 uModel; varying vec3 vWorld; void main(){vec4 w=uModel*vec4(aPos,1.0);vWorld=w.xyz;gl_Position=uMVP*vec4(aPos,1.0);}"
        val fs="precision mediump float; uniform vec4 uColor; uniform int uMaterial; uniform vec3 uCamera; varying vec3 vWorld; float hash(vec3 p){return fract(sin(dot(p,vec3(127.1,311.7,74.7)))*43758.5453);} float hash2(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);} void main(){vec3 p=vWorld; float n=hash(floor(p*5.0)); float fine=hash(floor(p*19.0)); vec3 c=uColor.rgb; if(uMaterial==0){float patch=hash2(floor(p.xz*1.7));float blades=hash2(floor(p.xz*24.0));float soil=hash2(floor(p.xz*4.0));c*=0.67+patch*0.25+fine*0.10+blades*0.10;c=mix(c,c*vec3(0.78,0.70,0.53),smoothstep(0.66,0.92,soil)*0.28);} else if(uMaterial==1){float grain=sin(p.y*38.0+sin(p.x*7.0)*2.0)*0.07;c*=0.78+grain+n*0.22;} else if(uMaterial==2){float fleck=hash(floor(p*11.0));c*=0.62+fleck*0.62;} else if(uMaterial==3){float strata=sin((p.x+p.y+p.z)*23.0)*0.08;c*=0.68+n*0.34+strata;} else if(uMaterial==4){c*=0.82+fine*0.28;} else if(uMaterial==5){float fur=hash(floor(p*34.0));c*=0.76+fur*0.34;}float light=0.82+0.18*max(0.0,normalize(vec3(0.35,1.0,0.25)).y);c*=light;float d=distance(vWorld,uCamera);float fog=smoothstep(42.0,105.0,d);vec3 fogColor=vec3(0.58,0.72,0.75);c=mix(c,fogColor,fog);gl_FragColor=vec4(c,1.0);}"
        program=GLES20.glCreateProgram()
        val v=shader(GLES20.GL_VERTEX_SHADER,vs);val f=shader(GLES20.GL_FRAGMENT_SHADER,fs)
        GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program)
        pos=GLES20.glGetAttribLocation(program,"aPos");color=GLES20.glGetUniformLocation(program,"uColor");material=GLES20.glGetUniformLocation(program,"uMaterial");modelUniform=GLES20.glGetUniformLocation(program,"uModel");cameraUniform=GLES20.glGetUniformLocation(program,"uCamera")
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
        draw(ground,0f,-.08f,0f,120f,1f,120f,.25f,.42f,.20f,0)
        val visibleNodes = synchronized(nodes) { nodes.toList() }
        for(n in visibleNodes){
            if(hypot(n.x-px,n.z-pz)>65f)continue
            when(n.kind) {
                0 -> {draw(cube,n.x,.85f,n.z,.34f,1.7f,.34f,.34f,.20f,.10f,1);draw(tree,n.x,1.75f,n.z,1.65f,2.05f,1.65f,.10f,.31f,.12f,2);draw(tree,n.x,2.55f,n.z,1.30f,1.85f,1.30f,.13f,.39f,.15f,2);draw(tree,n.x,3.20f,n.z,.88f,1.35f,.88f,.18f,.45f,.18f,2)}
                1 -> draw(rock,n.x,.52f,n.z,1.4f,.98f,1.18f,.42f,.44f,.42f,3)
                2 -> {
                    draw(tree,n.x,.48f,n.z,1.12f,.78f,1.12f,.13f,.34f,.12f,2)
                    draw(cube,n.x-.22f,.48f,n.z-.18f,.13f,.13f,.13f,.9f,.04f,.07f)
                    draw(cube,n.x+.18f,.52f,n.z+.12f,.13f,.13f,.13f,.95f,.08f,.1f)
                    draw(cube,n.x-.05f,.57f,n.z+.28f,.12f,.12f,.12f,.95f,.1f,.12f)
                }
                3 -> {
                    n.phase += dt
                    n.x += sin(n.phase*.7f)*dt*.35f
                    n.z += cos(n.phase*.53f)*dt*.3f
                    val bob=sin(n.phase*3f)*.035f
                    draw(cube,n.x,.9f+bob,n.z,.95f,.58f,.42f,.48f,.29f,.15f)
                    draw(cube,n.x,1.28f+bob,n.z-.27f,.28f,.58f,.27f,.52f,.32f,.17f)
                    draw(cube,n.x,1.57f+bob,n.z-.36f,.34f,.3f,.32f,.55f,.35f,.19f)
                    draw(cube,n.x-.13f,1.82f+bob,n.z-.4f,.09f,.28f,.09f,.3f,.2f,.1f)
                    draw(cube,n.x+.13f,1.82f+bob,n.z-.4f,.09f,.28f,.09f,.3f,.2f,.1f)
                    for(dx in listOf(-.3f,.3f)) for(dz in listOf(-.12f,.12f))
                        draw(cube,n.x+dx,.38f,n.z+dz,.12f,.65f,.12f,.25f,.16f,.09f)
                }
            }
        }
        // distant hills as low-poly mounds
        for(i in -4..4) for(j in -4..4) if(abs(i)+abs(j)>4) draw(tree,i*24f,-.4f,j*24f,8f,5f,8f,.25f,.42f,.24f)
    }
    private fun draw(mesh:FloatArray,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float,mat:Int=0){
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);Matrix.multiplyMM(mvp,0,vp,0,model,0)
        var buf=meshBuffers[mesh];if(buf==null){buf=ByteBuffer.allocateDirect(mesh.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();buf.put(mesh).position(0);meshBuffers[mesh]=buf}
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,mvp,0)
        GLES20.glUniform4f(color,r,g,b,1f);GLES20.glUniform1i(material,mat);GLES20.glUniformMatrix4fv(modelUniform,1,false,model,0);GLES20.glEnableVertexAttribArray(pos);GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,buf);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.size/3);GLES20.glDisableVertexAttribArray(pos)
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
        private fun meshRock():FloatArray {
            val v=ArrayList<Float>();val top=floatArrayOf(0f,.5f,0f)
            val ring=arrayOf(floatArrayOf(-.5f,0f,-.4f),floatArrayOf(.4f,0f,-.5f),floatArrayOf(.5f,0f,.35f),floatArrayOf(-.4f,0f,.5f))
            for(i in 0..3){for(p in arrayOf(top,ring[i],ring[(i+1)%4]))for(t in p)v.add(t)}
            return v.toFloatArray()
        }
    }
}
