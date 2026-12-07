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
    private var lx = 0f
    private var ly = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var wood = 0
    private var stone = 0
    private var food = 0
    private var hp = 100
    private var hunger = 100f
    private var thirst = 100f
    private var notice = "WILDLAND 3D  •  SURVIVE"
    private var noticeAt = 0L
    private var tick = System.currentTimeMillis()
    override fun onDraw(c: Canvas) {
        val now = System.currentTimeMillis()
        val dt = ((now - tick).coerceAtMost(1000L))/1000f
        tick = now
        hunger = (hunger - dt*.12f).coerceAtLeast(0f)
        thirst = (thirst - dt*.18f).coerceAtLeast(0f)
        if (hunger == 0f || thirst == 0f) hp = (hp - 1).coerceAtLeast(0)
        p.color = Color.argb(175, 10, 17, 15)
        c.drawRoundRect(18f,18f,330f,112f,16f,16f,p)
        p.color = Color.WHITE; p.textSize=19f; p.textAlign=Paint.Align.LEFT
        c.drawText("♥ $hp    WOOD $wood    STONE $stone",32f,48f,p)
        p.textSize=14f; p.color=Color.rgb(240,210,120)
        c.drawText("FOOD $food   HUNGER ${hunger.toInt()}   WATER ${thirst.toInt()}",32f,76f,p)
        p.color=Color.argb(100,255,255,255); c.drawCircle(92f,height-105f, sixty(),p)
        p.color=Color.argb(170,230,230,220); c.drawCircle(92f+lx*28f,height-105f+ly*28f,22f,p)
        action(c,width-150f,height-80f,"GATHER")
        action(c,width-150f,height-145f,"BUILD")
        action(c,width-150f,height-210f,"EAT")
        action(c,width-150f,height-275f,"HIT")
        p.color=Color.WHITE; p.textAlign=Paint.Align.CENTER; p.textSize=17f
        if(now-noticeAt<2300L) c.drawText(notice,width/2f,height*.18f,p)
        p.color=Color.argb(150,255,255,255); p.strokeWidth=3f
        c.drawLine(width*.68f,height*.48f,width*.72f,height*.48f,p)
        c.drawLine(width*.70f,height*.46f,width*.70f,height*.50f,p)
        postInvalidateOnAnimation()
    }
    private fun sixty()=58f
    private fun action(c:Canvas,x:Float,y:Float,s:String) {
        p.color=Color.argb(190,16,24,21); c.drawRoundRect(x,y,x+126f,y+49f,12f,12f,p)
        p.color=Color.WHITE;p.textSize=16f;p.textAlign=Paint.Align.CENTER;c.drawText(s,x+63f,y+31f,p)
    }
    private fun say(s:String){notice=s;noticeAt=System.currentTimeMillis()}
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val i=e.actionIndex; val id=e.getPointerId(i); val x=e.getX(i); val y=e.getY(i)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_POINTER_DOWN -> {
                if(x<width*.43f && y>height*.48f){leftId=id;lx=0f;ly=0f;lastX=x;lastY=y}
                else if(x>width*.43f && y<height-300f){rightId=id;lastX=x;lastY=y}
                else if(x>width-170f){
                    when { y>height-100f -> { val got=game.gather(); if(got==1)wood+=2 else if(got==2)stone+=2 else if(got==3)food++; say(if(got==0)"No resource nearby" else "Resource collected") }
                        y>height-165f -> say(if(game.build())"Foundation placed" else "Need 8 wood + 4 stone").also { if(wood>=8&&stone>=4){wood-=8;stone-=4} }
                        y>height-230f -> {if(food>0){food--;hunger=(hunger+30).coerceAtMost(100f);thirst=(thirst+5).coerceAtMost(100f);say("Berry eaten")}else say("Find berries first")}
                        else -> say("You swing your tool")
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for(k in 0 until e.pointerCount){
                    val pid=e.getPointerId(k);val xx=e.getX(k);val yy=e.getY(k)
                    if(pid==leftId){val dx=xx-lastX;val dy=yy-lastY;val len=hypot(dx,dy).coerceAtLeast(1f);lx=(dx/len).coerceIn(-1f,1f);ly=(dy/len).coerceIn(-1f,1f);game.setMove(lx,ly)}
                    if(pid==rightId){game.look((xx-lastX)*.004f,(yy-lastY)*.003f)}
                    if(pid==leftId||pid==rightId){lastX=xx;lastY=yy}
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_POINTER_UP,MotionEvent.ACTION_CANCEL -> {
                if(id==leftId){leftId=-1;lx=0f;ly=0f;game.setMove(0f,0f)}
                if(id==rightId)rightId=-1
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
    private var program=0; private var pos=0; private var color=0
    private var last=System.nanoTime()
    private data class Node(val x:Float,val z:Float,val kind:Int)
    private val nodes=ArrayList<Node>()
    private val tree=meshPyramid(); private val cube=meshCube(); private val rock=meshRock(); private val ground=meshPlane()
    init {
        val r=kotlin.random.Random(42)
        repeat(90){ val x=r.nextFloat()*90f-45f; val z=r.nextFloat()*90f-45f; if(hypot(x,z)>7f)nodes.add(Node(x,z,if(r.nextInt(100)<65)0 else 1)) }
    }
    fun setMove(x:Float,y:Float){side=x;forward=y}
    fun look(dx:Float,dy:Float){yaw-=dx;pitch=(pitch+dy).coerceIn(-.65f,.65f)}
    fun gather():Int {
        val fz=cos(yaw);val fx=-sin(yaw)
        val target=nodes.filter{hypot(it.x-px,it.z-pz)<3.8f}.minByOrNull{hypot(it.x-px,it.z-pz)} ?: return 0
        nodes.remove(target);return if(target.kind==0)1 else 2
    }
    fun build():Boolean= true
    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?){
        GLES20.glClearColor(.48f,.68f,.78f,1f);GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val vs="attribute vec3 aPos; uniform mat4 uMVP; void main(){gl_Position=uMVP*vec4(aPos,1.0);}"
        val fs="precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}"
        program=GLES20.glCreateProgram()
        val v=shader(GLES20.GL_VERTEX_SHADER,vs);val f=shader(GLES20.GL_FRAGMENT_SHADER,fs)
        GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program)
        pos=GLES20.glGetAttribLocation(program,"aPos");color=GLES20.glGetUniformLocation(program,"uColor")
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
        draw(ground,0f,-.08f,0f,120f,1f,120f,.22f,.39f,.19f)
        for(n in nodes){
            if(hypot(n.x-px,n.z-pz)>65f)continue
            if(n.kind==0){draw(cube,n.x,.85f,n.z,.34f,1.7f,.34f,.34f,.20f,.10f);draw(tree,n.x,2.4f,n.z,1.5f,2.5f,1.5f,.12f,.39f,.16f)}
            else draw(rock,n.x,.48f,n.z,1.2f,.85f,1.0f,.42f,.44f,.42f)
        }
        // distant hills as low-poly mounds
        for(i in -4..4) for(j in -4..4) if(abs(i)+abs(j)>4) draw(tree,i*24f,-.4f,j*24f,8f,5f,8f,.25f,.42f,.24f)
    }
    private fun draw(mesh:FloatArray,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float){
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);Matrix.multiplyMM(mvp,0,vp,0,model,0)
        val buf=ByteBuffer.allocateDirect(mesh.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();buf.put(mesh).position(0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,mvp,0)
        GLES20.glUniform4f(color,r,g,b,1f);GLES20.glEnableVertexAttribArray(pos);GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,buf);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.size/3);GLES20.glDisableVertexAttribArray(pos)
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
