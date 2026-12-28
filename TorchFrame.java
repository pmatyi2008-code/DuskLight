import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class TorchFrame {
    static int intensity(Item item) {
        if(item==Items.TORCH) return 14;
        if(item==Items.SOUL_TORCH) return 10;
        if(item==Items.REDSTONE_TORCH) return 7;
        return 0;
    }
    static Vec3 offset(Vec3 eye, Vec3 view, boolean rightMain, int main, int off) {
        double side=(main==off?0:(main>off?1:-1))*(rightMain?0.34:-0.34);
        Vec3 right=new Vec3(-view.z,0,view.x).normalize();
        return eye.add(right.scale(side)).add(view.scale(0.31)).add(0,-0.39,0);
    }
    // Keep all fog distances unchanged. Use only the lowest mantissa bits of
    // the frame colour for 1/32 block precision. Empty hands leave it untouched.
    static float axis(float base, double coord) {
        int value=(int)Math.round(coord*32.0)+512;
        return Float.intBitsToFloat((Float.floatToRawIntBits(Math.max(base,0.000001f))&~1023)|(value&1023));
    }
    static FogData encode(FogData data,Vec3 pos,int level,boolean submerged) {
        if(level<=0 || pos.lengthSqr()>225) return data;
        var c=data.color;
        c.x=axis(c.x,pos.x); c.y=axis(c.y,pos.y); c.z=axis(c.z,pos.z);
        int alpha=Float.floatToRawIntBits(c.w);
        if(c.w==1.0f)alpha--;
        c.w=Float.intBitsToFloat((alpha&~16383)|10704|level);
        return data;
    }
    public static FogData frame(FogData data,Camera camera,float partial,FogType fluid) {
        boolean wet=fluid==FogType.WATER;
        if(camera.entity() instanceof Player p && !p.isSpectator()){
            int main=intensity(p.getMainHandItem().getItem());
            int off=intensity(p.getOffhandItem().getItem());
            if(main+off>0){
                Vec3 eye=p.getEyePosition(partial).subtract(camera.position());
                if(eye.lengthSqr()<4096) return encode(data,offset(eye,p.getViewVector(partial),
                    p.getMainArm()==HumanoidArm.RIGHT,main,off),Math.max(main,off),wet);
            }
        }
        return encode(data,Vec3.ZERO,0,wet);
    }
    static int held(Player p) {
        if(p==null || p.isSpectator())return 0;
        return Math.max(intensity(p.getMainHandItem().getItem()),intensity(p.getOffhandItem().getItem()));
    }
    static Player local(){
        var game=net.minecraft.client.Minecraft.getInstance();
        return game==null ? null : game.player;
    }
    static int illuminate(int base, int level, double distanceSquared){
        if(level<=0 || distanceSquared>=level*level)return base;
        int light=(int)Math.round(16*(level-Math.sqrt(distanceSquared)));
        return (base&~255)|Math.max(base&255,light);
    }
    public static int handLight(int base){
        return illuminate(base,held(local()),0);
    }
    public static int entityLight(int base,net.minecraft.world.entity.Entity target,float partial){
        Player p=local();
        int level=held(p);
        if(level==0 || target.level()!=p.level())return base;
        if(target==p)return illuminate(base,level,0);
        return illuminate(base,level,p.getEyePosition(partial).add(0,-0.39,0).distanceToSqr(target.getLightProbePosition(partial)));
    }
    public static int particleLight(int base,net.minecraft.client.particle.Particle particle){
        Player p=local();
        int level=held(p);
        if(level==0)return base;
        return illuminate(base,level,p.getEyePosition().add(0,-0.39,0).distanceToSqr(particle.getBoundingBox().getCenter()));
    }
    public static void slot(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,Player p,ItemStack stack){
        int level=held(p);
        if(level==0)return;
        boolean source=intensity(stack.getItem())>0 && (stack==p.getMainHandItem() || stack==p.getOffhandItem());
        int alpha=(source?108:58)*level/14;
        g.fillGradient(x-1,y-1,x+17,y+17,(alpha<<24)|0xffcd83,((alpha/3)<<24)|0xff9238);
        if(source)g.outline(x-1,y-1,18,18,0x9fffd495);
    }
}
