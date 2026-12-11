package voidclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import java.util.*;
import org.lwjgl.glfw.GLFW;

/** Compact, centered module browser styled after the Void Client reference. */
public class ClickGui extends Screen {
    private static final String[] CATS = {"All", "Combat", "ESP", "Fly", "Player", "Protection"};
    private static final String[] THEMES = {"Workspace", "Midnight"};
    static int theme = 1;
    private int selected = 2, moduleScroll, playerScroll;
    private Module focused;
    private String search="", numericInput="";
    private boolean searchActive, waitingForBind, waitingForCrystalBind, editingNumber;

    ClickGui() {
        super(Text.literal("Void Client"));
        focused=Modules.ALL.stream().filter(m->m.name.equals("BlockESP")).findFirst().orElse(null);
    }
    private int w() { return Math.max(1,(int)(Math.min(925,width*0.755)*GuiSettingsScreen.scalePercent/100.0)); }
    private int h() { return Math.max(1,(int)(Math.min(572,height*0.83)*GuiSettingsScreen.scalePercent/100.0)); }
    private int x() { return (width - w()) / 2; }
    private int y() { return (height - h()) / 2; }
    private boolean topCategories() { return false; }
    private int sideWidth() { return Math.max(72,Math.min(126,(int)(w()*0.152))); }
    private int contentY() { return y()+68; }
    private int bodyHeight() { return h()-105; }
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private int accent() { return GuiSettingsScreen.ACCENTS[GuiSettingsScreen.accentIndex]; }
    private int columns() { return w()-sideWidth()-rightWidth()-66 >= 330 ? 2 : 1; }
    private int rightWidth() { return Math.max(120,Math.min(284,(int)(w()*0.342))); }
    private int cardHeight() { return 72; }
    private int cardGap() { return 12; }
    private int listY() { return contentY()+111; }
    private int visibleRows() { return Math.max(1,(contentY()+bodyHeight()-36-listY())/(cardHeight()+cardGap())); }
    private int cardWidth(int mainW) { return (mainW-(columns()-1)*6)/columns(); }
    private int categoryStep() { return Math.max(32,Math.min(47,(bodyHeight()-165)/Math.max(1,CATS.length-1))); }
    private int categoryY(int index) { return contentY()+20+index*categoryStep(); }
    private List<Module> modules() { return Modules.ALL.stream()
        .filter(m -> selected==0 || m.category.equals(categoryKey(CATS[selected])))
        .filter(m -> search.isBlank() || m.name.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
            || m.info.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList(); }
    private static String categoryKey(String category) { return category.equals("ESP") ? "Render" : category; }
    private static String on(boolean v) { return v ? "ON" : "OFF"; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fill(0, 0, width, height, 0xE60B101A);
        for (int i=0;i<46;i++) {
            int sx=Math.floorMod(i*97+31,width), sy=Math.floorMod(i*53+17,height);
            c.fill(sx,sy,sx+1,sy+1,(i%4==0)?0x508E9AAF:0x28798A9C);
        }
    }

    @Override public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        int x=x(), y=y(), w=w(), h=h(), a=accent();
        int edge = theme == 0 ? 0xFF222733 : 0xFF173248;
        int shell = theme == 1 ? 0xF1090C11 : 0xF0181B20;
        rounded(c,x+5,y+8,w,h,12,0x60000000);
        rounded(c,x-1,y-1,w+2,h+2,12,edge); rounded(c,x,y,w,h,11,shell);
        rounded(c,x,y,w,58,11,theme==1?0xFF141925:0xFF191D24);
        c.fill(x+12,y+48,x+w-12,y+58,theme==1?0xFF141925:0xFF191D24);
        c.drawText(textRenderer,Text.literal("VOID CLIENT").formatted(net.minecraft.util.Formatting.ITALIC),x+34,y+12,0xFFF0F1F5,false);
        c.drawText(textRenderer,"MODULES",x+34,y+32,0xFF9AA1AC,false);
        rounded(c,x+w-184,y+12,156,34,8,theme==0?0xFF282832:0xFF20252C);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal(CATS[selected].toUpperCase(Locale.ROOT)).formatted(net.minecraft.util.Formatting.ITALIC),x+w-106,y+23,a);

        int side=sideWidth(), right=rightWidth();
        int sy=contentY(), bodyH=bodyHeight();
        if(topCategories()){
            int navY=y+50,navW=(w-24-(CATS.length-1)*5)/CATS.length;
            for(int i=0;i<CATS.length;i++){
                int nx=x+12+i*(navW+5);
                c.fill(nx,navY,nx+navW,navY+26,i==selected?0xFF1F3A32:0xFF1A2429);
                if(i==selected)c.fill(nx,navY+24,nx+navW,navY+26,a);
                c.drawCenteredTextWithShadow(textRenderer,textRenderer.trimToWidth(CATS[i],navW-8),nx+navW/2,navY+9,i==selected?0xFFFFFFFF:0xFF9DA4AE);
            }
        }else{
            rounded(c,x+12,sy,side-20,bodyH,10,theme==1?0xFF10141D:0xFF121721);
            for(int i=0;i<CATS.length;i++){
                int ry=categoryY(i);
                if(i==selected){rounded(c,x+20,ry,side-37,34,7,theme==0?0xFF282329:0xFF202832);c.fill(x+20,ry+5,x+22,ry+29,a);}
                c.drawText(textRenderer,Text.literal(CATS[i].toUpperCase(Locale.ROOT)).formatted(net.minecraft.util.Formatting.ITALIC),x+33,ry+11,i==selected?0xFFFFFFFF:0xFF9DA4AE,false);
            }
        }

        int mainX=x+side+18, rightX=x+w-right-12, mainW=rightX-mainX-24;
        c.drawText(textRenderer,Text.literal(CATS[selected].toUpperCase(Locale.ROOT)).formatted(net.minecraft.util.Formatting.ITALIC),mainX+2,sy+10,a,false);
        String subtitle=selected==0?"Browse all modules":CATS[selected].equals("ESP")?"Visual modules":CATS[selected].equals("Fly")?"Movement modules":CATS[selected]+" modules";
        c.drawText(textRenderer,textRenderer.trimToWidth(subtitle,mainW-8),mainX+2,sy+28,0xFF9DA4AE,false);
        rounded(c,mainX,sy+58,mainW,36,8,0xFF0D1119);
        c.drawText(textRenderer,textRenderer.trimToWidth(search.isEmpty()?"Search modules...":"Search: "+search+(searchActive?"_":""),mainW-24),mainX+14,sy+70,search.isEmpty()?0xFF858B98:0xFFE6E8EB,false);
        int listY=listY(), columns=columns(), cardW=cardWidth(mainW), cardH=cardHeight(), gap=cardGap(), rows=visibleRows();
        List<Module> list=modules(); moduleScroll=Math.max(0,Math.min(moduleScroll,Math.max(0,list.size()-rows*columns)));
        for(int i=moduleScroll;i<list.size() && i<moduleScroll+rows*columns;i++){
            Module m=list.get(i); int local=i-moduleScroll, cx=mainX+(local%columns)*(cardW+gap), cy=listY+(local/columns)*(cardH+gap);
            boolean hover=in(mx,my,cx,cy,cardW,cardH);
            int cardColor=m.enabled?0xFF251F24:(m==focused||hover?0xFF242832:0xFF1B2029);
            rounded(c,cx,cy,cardW,cardH,7,cardColor);
            c.fill(cx,cy+6,cx+2,cy+cardH-6,m.enabled?a:(m==focused?0xFF727B8B:0xFF333A47));
            c.drawText(textRenderer,Text.literal(textRenderer.trimToWidth(displayName(m),cardW-60)).formatted(net.minecraft.util.Formatting.ITALIC),cx+12,cy+12,0xFFF1F1F4,false);
            c.drawText(textRenderer,m.enabled?"ON":"OFF",cx+12,cy+39,m.enabled?a:0xFF9097A4,false);
            int sw=cx+cardW-44; drawSmallSwitch(c,sw,cy+26,m.enabled,a);
        }

        rounded(c,rightX,sy,right,bodyH,9,0xFF1B2029);
        c.drawText(textRenderer,Text.literal("MODULE SETTINGS").formatted(net.minecraft.util.Formatting.ITALIC),rightX+18,sy+16,0xFF9DA4AE,false);
        if(focused==null){c.drawText(textRenderer,Text.literal("Choose a module").formatted(net.minecraft.util.Formatting.ITALIC),rightX+18,sy+43,0xFFFFFFFF,false);c.drawText(textRenderer,"Settings appear here.",rightX+18,sy+64,0xFF9DA4AE,false);}
        else {
            c.drawText(textRenderer,Text.literal(displayName(focused)).formatted(net.minecraft.util.Formatting.ITALIC),rightX+18,sy+43,0xFFF1F1F4,false);
            int cfgY;
            if(focused.name.equals("BlockESP")){
                c.drawText(textRenderer,"Blocks",rightX+18,sy+62,0xFF9DA4AE,false);
                int descEnd=drawWrapped(c,"Highlight the blocks you choose through walls. Hover one to see names and grouped counts.",rightX+18,sy+82,right-42,0xFFE5E7ED);
                c.fill(rightX+18,descEnd+8,rightX+right-18,descEnd+9,0xFF343A47);
                cfgY=sy+140;
            }else{
                c.drawText(textRenderer,textRenderer.trimToWidth(focused.info,right-42),rightX+18,sy+61,0xFF9DA4AE,false);
                c.fill(rightX+18,sy+89,rightX+right-18,sy+90,0xFF343A47);
                cfgY=sy+99;
            }
            drawSettings(c,mx,my,rightX+18,cfgY,right-36,sy+bodyH-62);
            String bind=waitingForBind?"Press a key · Esc clears":"Bind: "+(focused.keyCode<0?"Not bound":GLFW.glfwGetKeyName(focused.keyCode,0));
            if(bind.endsWith("null"))bind="Bind: Key "+focused.keyCode;
            c.drawText(textRenderer,bind,rightX+18,sy+bodyH-27,0xFF9DA4AE,false);
        }
        c.drawText(textRenderer,"VOID CLIENT  /  "+CATS[selected].toUpperCase(Locale.ROOT),x+side+18,y+h-52,0xFF9DA4AE,false);
        c.drawText(textRenderer,"Right Shift to close",x+w-138,y+h-52,0xFF9DA4AE,false);
        drawGear(c,x+(side-18)/2,y+h-66,a);
    }

    private void drawGear(DrawContext c,int gx,int gy,int color){
        c.fill(gx+7,gy,gx+11,gy+18,color);c.fill(gx,gy+7,gx+18,gy+11,color);
        c.fill(gx+2,gy+2,gx+6,gy+6,color);c.fill(gx+12,gy+2,gx+16,gy+6,color);
        c.fill(gx+2,gy+12,gx+6,gy+16,color);c.fill(gx+12,gy+12,gx+16,gy+16,color);
        c.fill(gx+5,gy+5,gx+13,gy+13,color);c.fill(gx+8,gy+8,gx+10,gy+10,0xFF10141D);
    }

    private static void rounded(DrawContext c,int x,int y,int w,int h,int radius,int color){
        if(w<=0||h<=0)return;
        int r=Math.max(0,Math.min(radius,Math.min(w/2,h/2)));
        if(r==0){c.fill(x,y,x+w,y+h,color);return;}
        c.fill(x,y+r,x+w,y+h-r,color);
        for(int row=0;row<r;row++){
            double inner=r-row;
            int inset=r-(int)Math.floor(Math.sqrt((double)r*r-inner*inner));
            c.fill(x+inset,y+row,x+w-inset,y+row+1,color);
            c.fill(x+inset,y+h-1-row,x+w-inset,y+h-row,color);
        }
    }

    private static void drawSmallSwitch(DrawContext c,int x,int y,boolean on,int color){
        rounded(c,x,y,34,17,9,on?color:0xFF3B414E);
        rounded(c,on?x+18:x+2,y+2,13,13,7,0xFFF3F2F4);
    }

    private static void drawSwitch(DrawContext c,int x,int y,boolean on,int color){
        rounded(c,x,y,52,22,11,on?color:0xFF3B414E);
        rounded(c,on?x+30:x+3,y+3,16,16,8,0xFFF3F2F4);
    }

    private int drawWrapped(DrawContext c,String value,int x,int y,int maxWidth,int color){
        StringBuilder line=new StringBuilder();
        int lines=0;
        for(String word:value.split(" ")){
            String candidate=line.isEmpty()?word:line+" "+word;
            if(!line.isEmpty()&&textRenderer.getWidth(candidate)>maxWidth){
                c.drawText(textRenderer,line.toString(),x,y+lines*11,color,false);
                lines++;line.setLength(0);line.append(word);
            }else{
                if(!line.isEmpty())line.append(' ');
                line.append(word);
            }
        }
        if(!line.isEmpty()){c.drawText(textRenderer,line.toString(),x,y+lines*11,color,false);lines++;}
        return y+lines*11;
    }

    private static String displayName(Module module) {
        return module.name.replaceAll("(?<=[a-z])(?=[A-Z])"," ");
    }

    private void row(DrawContext c,int x,int y,int w,String label,boolean enabled){
        boolean toggle=label.endsWith(" ON")||label.endsWith(" OFF")||label.startsWith("Enabled:")
            ||label.startsWith("Mode: On bind")||label.startsWith("Mode: Look at anchor");
        String clean=label.replace(": ON","").replace(": OFF","").replace("  ON","").replace("  OFF","");
        rounded(c,x,y,w,24,5,0xFF20252F);
        c.drawText(textRenderer,textRenderer.trimToWidth(clean,toggle?w-54:w-12),x+9,y+8,0xFFE6E8EB,false);
        if(toggle)drawSmallSwitch(c,x+w-39,y+4,enabled,accent());
    }

    private void drawSettings(DrawContext c,int mx,int my,int rx,int cy,int rw,int bottom){
        Module m=focused; int row=0;
        if(m.name.equals("FriendProtection")){
        c.drawText(textRenderer,"ONLINE PLAYERS · click to protect",rx,cy,accent(),false); cy+=22;
            var players=client.world==null?List.<PlayerEntity>of():client.world.getPlayers().stream().filter(p->p!=client.player).toList();
            playerScroll=Math.max(0,Math.min(playerScroll,Math.max(0,players.size()-Math.max(1,(bottom-cy)/25))));
            for(int i=playerScroll;i<players.size()&&cy+23<bottom;i++,cy+=25){PlayerEntity p=players.get(i);row(c,rx,cy,rw,p.getName().getString()+"  "+on(Modules.isFriend(p)),Modules.isFriend(p));}
            if(players.isEmpty()) c.drawText(textRenderer,"No other players are online",rx,cy+4,0xFF9DA4AE,false);
            return;
        }
        if(m.name.equals("BlockESP")){
            c.drawText(textRenderer,"Range",rx,cy+7,0xFFE6E8EB,false);
            c.drawText(textRenderer,Esp.blockRange+" blocks",rx+rw-58,cy+7,accent(),false);
            int trackX=rx,trackW=rw,trackY=cy+27;
            double rangeProgress=Math.cbrt(Math.max(0,Math.min(1,(Esp.blockRange-32)/480.0)));
            int fillW=(int)Math.round(trackW*rangeProgress);
            rounded(c,trackX,trackY,trackW,4,2,0xFF363D4B);
            rounded(c,trackX,trackY,fillW,4,2,accent());
            rounded(c,trackX+fillW-7,trackY-5,14,14,7,0xFFF0E7E3);
            c.drawText(textRenderer,"Block list",rx,cy+54,0xFFE6E8EB,false);
            rounded(c,rx,cy+73,rw,32,6,0xFF10141D);
            c.drawText(textRenderer,Esp.targets.size()+" selected blocks",rx+10,cy+84,0xFFE6E8EB,false);
            c.drawText(textRenderer,"Tracers",rx,cy+123,0xFFE6E8EB,false);
            drawSmallSwitch(c,rx+rw-34,cy+119,Esp.blockTracers,accent());
            return;
        }
        if(m.name.equals("EntityESP")){
            row(c,rx,cy+row++*27,rw,"Players: "+on(Esp.players),Esp.players);
            row(c,rx,cy+row++*27,rw,"Mobs: "+on(Esp.mobs),Esp.mobs);
            row(c,rx,cy+row++*27,rw,"Range: "+Esp.entityRange+" (click to cycle)",false); return;
        }
        if(m.name.equals("Health Indicator")){
            row(c,rx,cy+row++*27,rw,"Players: "+on(Esp.healthPlayers),Esp.healthPlayers);
            row(c,rx,cy+row++*27,rw,"Mobs: "+on(Esp.healthMobs),Esp.healthMobs);
            row(c,rx,cy+row++*27,rw,"Size: "+String.format(Locale.ROOT,"%.1fx",Esp.healthSize),false); return;
        }
        if(m.name.equals("PlayerCoords")){row(c,rx,cy,rw,"Maximum range: "+Esp.coordsRange+" (click to cycle)",false);return;}
        if(m.category.equals("Fly")){String value=editingNumber&&focused==m?numericInput+"_ (Enter to apply)":(m.name.equals("BoatFly")?"Boat speed: "+Fly.boatSpeed:"Speed: "+Fly.speed)+" blocks/s · right click to type";row(c,rx,cy,rw,value,false);return;}
        if(m.name.equals("AutoTotem")){
            row(c,rx,cy+row++*27,rw,"Open inventory: "+on(Modules.autoTotemOpenInventory),Modules.autoTotemOpenInventory);
            row(c,rx,cy+row++*27,rw,"Delay: "+Modules.autoTotemDelayMs+" ms",false);return;
        }
        if(m.name.equals("Xray")){
            row(c,rx,cy,rw,"Mode: Normal Xray · blocks hidden, ores visible",false);
            c.drawText(textRenderer,"Seed prediction mode needs a world-generation predictor.",rx,cy+34,0xFF9DA4AE,false);
            c.drawText(textRenderer,"It is not enabled in this build.",rx,cy+47,0xFF9DA4AE,false);return;
        }
        if(m.name.equals("AimAssist")){
            row(c,rx,cy+row++*27,rw,"Range: "+String.format(Locale.ROOT,"%.1f",Modules.aimAssistRange),false);
            row(c,rx,cy+row++*27,rw,"Turn strength: "+Math.round(Modules.aimAssistStrength*100)+"%",false);
            row(c,rx,cy+row++*27,rw,"Field of view: "+Math.round(Modules.aimAssistFov)+"°",false);return;
        }
        if(m.name.equals("AutoClicker")){row(c,rx,cy,rw,"Clicks per second: "+Modules.autoClickerCps,false);return;}
        if(m.name.equals("AirPlace")){row(c,rx,cy,rw,"Right-click empty air to place at your feet",false);return;}
        if(m.name.equals("AutoAnchor")){
            row(c,rx,cy+row++*27,rw,"Mode: "+(AutoAnchor.onBind?"On bind":"Look at anchor"),AutoAnchor.onBind);
            row(c,rx,cy+row++*27,rw,"Detonate: "+on(AutoAnchor.detonate),AutoAnchor.detonate);
            row(c,rx,cy+row++*27,rw,"Double anchor: "+on(AutoAnchor.doubleAnchor),AutoAnchor.doubleAnchor);
            row(c,rx,cy+row++*27,rw,"Safe anchor: "+on(AutoAnchor.safeAnchor),AutoAnchor.safeAnchor);
            row(c,rx,cy+row++*27,rw,"Aim assist: "+on(AutoAnchor.aimAssist),AutoAnchor.aimAssist);return;
        }
        if(m.name.equals("CrystalAura")){
            String mode=CrystalAura.activationMode==0?"Automatic":CrystalAura.activationMode==1?"Hold use key":"Keybind toggle";
            String key=waitingForCrystalBind?"Press a key · Esc clears":CrystalAura.activationKeyCode<0?"Not bound":GLFW.glfwGetKeyName(CrystalAura.activationKeyCode,0);
            if(key==null)key="Key "+CrystalAura.activationKeyCode;
            row(c,rx,cy+row++*27,rw,"Activation: "+mode,false);
            row(c,rx,cy+row++*27,rw,"Activation key: "+key,false);
            row(c,rx,cy+row++*27,rw,"Fast crystal placement: "+on(CrystalAura.fastPlace),CrystalAura.fastPlace);
            row(c,rx,cy+row++*27,rw,"Fast delay: "+CrystalAura.fastDelayMs+" ms",false);
            row(c,rx,cy+row++*27,rw,"Target players: "+on(CrystalAura.players),CrystalAura.players);
            row(c,rx,cy+row++*27,rw,"Target mobs: "+on(CrystalAura.mobs),CrystalAura.mobs);
            row(c,rx,cy+row++*27,rw,"Target by health: "+on(CrystalAura.byHealth),CrystalAura.byHealth);
            row(c,rx,cy+row++*27,rw,"Auto obsidian: "+on(CrystalAura.autoObsidian),CrystalAura.autoObsidian);
            row(c,rx,cy+row++*27,rw,"Anti suicide: "+on(CrystalAura.antiSuicide),CrystalAura.antiSuicide); return;
        }
        row(c,rx,cy,rw,"Enabled: "+on(m.enabled),m.enabled);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled){
        double mx=click.x(),my=click.y();int button=click.button();int x=x(),y=y(),w=w(),h=h(),side=sideWidth(),right=rightWidth();
        if(waitingForBind||waitingForCrystalBind)return true;
        int sy=contentY(),bodyH=bodyHeight(),mainX=x+side+18,rightX=x+w-right-12,mainW=rightX-mainX-24;
        if(in(mx,my,x+(side-18)/2,y+h-66,18,18)){client.setScreen(new GuiSettingsScreen(this));return true;}
        if(topCategories()){int navY=y+50,navW=(w-24-(CATS.length-1)*5)/CATS.length;for(int i=0;i<CATS.length;i++)if(in(mx,my,x+12+i*(navW+5),navY,navW,26)){selected=i;moduleScroll=0;focused=null;return true;}}
        else {for(int i=0;i<CATS.length;i++)if(in(mx,my,x+20,categoryY(i),side-37,34)){selected=i;moduleScroll=0;focused=null;return true;}}
        if(in(mx,my,mainX,sy+58,mainW,36)){searchActive=true;editingNumber=false;return true;}
        searchActive=false;
        int cardW=cardWidth(mainW),cardH=cardHeight(),gap=cardGap(),listY=listY(),columns=columns(),rows=visibleRows();
        List<Module> list=modules();
        for(int i=moduleScroll;i<list.size()&&i<moduleScroll+rows*columns;i++){
            int local=i-moduleScroll,cx=mainX+(local%columns)*(cardW+gap),cy=listY+(local/columns)*(cardH+gap);
            if(in(mx,my,cx,cy,cardW,cardH)){Module m=list.get(i);focused=m;editingNumber=false;if(mx>=cx+cardW-58)m.toggle();return true;}
        }
        if(focused!=null&&in(mx,my,rightX+12,sy+bodyH-40,right-24,30)){waitingForBind=true;editingNumber=false;return true;}
        if(focused!=null&&focused.name.equals("BlockESP")&&in(mx,my,rightX+18,sy+140,right-36,bodyH-202)){
            int relY=(int)my-(sy+140);
            if(relY<48){int trackX=rightX+18,trackW=right-36;double progress=Math.max(0,Math.min(1,(mx-trackX)/(double)Math.max(1,trackW)));int raw=32+(int)Math.round(480*Math.pow(progress,3));Esp.blockRange=32+32*(int)Math.round((raw-32)/32.0);Esp.reset();}
            else if(relY<112)client.setScreen(new EspScreen(true,this));
            else if(relY<156)Esp.blockTracers=!Esp.blockTracers;
            return true;
        }
        if(focused!=null&&focused.name.equals("BlockESP"))return true;
        int configStart=focused!=null&&focused.name.equals("BlockESP")?sy+140:sy+99;
        if(focused!=null&&in(mx,my,rightX+12,configStart,right-24,sy+bodyH-62-configStart)){
            int cy=sy+99+(int)(my-(sy+99))/27;String n=focused.name;
            if(n.equals("FriendProtection")&&client.world!=null){var ps=client.world.getPlayers().stream().filter(p->p!=client.player).toList();int idx=playerScroll+(int)(my-(sy+121))/25;if(idx>=0&&idx<ps.size())Modules.toggleFriend(ps.get(idx));return true;}
            if(n.equals("BlockESP")){if(cy==0){Esp.blockRange=Esp.blockRange>=512?32:Esp.blockRange+32;Esp.reset();}else if(cy==1)client.setScreen(new EspScreen(true,this));else if(cy==2)Esp.blockTracers=!Esp.blockTracers;return true;}
            if(n.equals("EntityESP")){if(cy==0)Esp.players=!Esp.players;else if(cy==1)Esp.mobs=!Esp.mobs;else if(cy==2)Esp.entityRange=Esp.entityRange>=512?32:Esp.entityRange+32;return true;}
            if(n.equals("Health Indicator")){if(cy==0)Esp.healthPlayers=!Esp.healthPlayers;else if(cy==1)Esp.healthMobs=!Esp.healthMobs;else if(cy==2)Esp.healthSize=Esp.healthSize>=3?0.5f:Esp.healthSize+0.5f;return true;}
            if(n.equals("PlayerCoords")){Esp.coordsRange=Esp.coordsRange>=512?32:Esp.coordsRange+32;return true;}
            if(focused.category.equals("Fly")){
                if(button==1){editingNumber=true;numericInput="";return true;}
                if(n.equals("BoatFly"))Fly.boatSpeed=Fly.boatSpeed>=100?5:Fly.boatSpeed+5;else Fly.speed=Fly.speed>=500?5:Fly.speed+25;return true;
            }
            if(n.equals("AutoTotem")){if(cy==0)Modules.autoTotemOpenInventory=!Modules.autoTotemOpenInventory;else if(cy==1)Modules.autoTotemDelayMs=Modules.autoTotemDelayMs>=1000?0:Modules.autoTotemDelayMs+50;return true;}
            if(n.equals("AimAssist")){switch(cy){case 0->Modules.aimAssistRange=Modules.aimAssistRange>=12?2:Modules.aimAssistRange+1;case 1->Modules.aimAssistStrength=Modules.aimAssistStrength>=0.9f?0.1f:Modules.aimAssistStrength+0.1f;case 2->Modules.aimAssistFov=Modules.aimAssistFov>=180?20:Modules.aimAssistFov+20;}return true;}
            if(n.equals("AutoClicker")){Modules.autoClickerCps=Modules.autoClickerCps>=20?1:Modules.autoClickerCps+1;return true;}
            if(n.equals("AutoAnchor")){switch(cy){case 0->AutoAnchor.onBind=!AutoAnchor.onBind;case 1->AutoAnchor.detonate=!AutoAnchor.detonate;case 2->AutoAnchor.doubleAnchor=!AutoAnchor.doubleAnchor;case 3->AutoAnchor.safeAnchor=!AutoAnchor.safeAnchor;case 4->AutoAnchor.aimAssist=!AutoAnchor.aimAssist;}return true;}
            if(n.equals("CrystalAura")){
                switch(cy){case 0->{CrystalAura.activationMode=(CrystalAura.activationMode+1)%3;}
                    case 1->{waitingForCrystalBind=true;return true;}
                    case 2->CrystalAura.fastPlace=!CrystalAura.fastPlace;
                    case 3->CrystalAura.fastDelayMs=CrystalAura.fastDelayMs>=100?0:CrystalAura.fastDelayMs+5;
                    case 4->CrystalAura.players=!CrystalAura.players;
                    case 5->CrystalAura.mobs=!CrystalAura.mobs;
                    case 6->CrystalAura.byHealth=!CrystalAura.byHealth;
                    case 7->CrystalAura.autoObsidian=!CrystalAura.autoObsidian;
                    case 8->CrystalAura.antiSuicide=!CrystalAura.antiSuicide;}return true;
            }
        }
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean mouseScrolled(double mx,double my,double h,double v){
        int x=x(),w=w(),right=rightWidth();
        if(focused!=null&&focused.name.equals("FriendProtection")&&mx>=x+w-right-12)playerScroll=Math.max(0,playerScroll-(int)Math.signum(v));
        else moduleScroll=Math.max(0,moduleScroll-(int)Math.signum(v)*2);return true;
    }
    @Override public boolean keyPressed(KeyInput input){
        int keyCode=input.key();
        if(waitingForCrystalBind){CrystalAura.activationKeyCode=keyCode==GLFW.GLFW_KEY_ESCAPE?-1:keyCode;waitingForCrystalBind=false;return true;}
        if(waitingForBind){
            focused.keyCode=keyCode==GLFW.GLFW_KEY_ESCAPE?-1:keyCode;
            if(focused.keyCode>=0)Modules.suppressCurrentBindPress(focused);
            waitingForBind=false;return true;
        }
        if(editingNumber){
            if(keyCode==GLFW.GLFW_KEY_ESCAPE){editingNumber=false;return true;}
            if(keyCode==GLFW.GLFW_KEY_ENTER||keyCode==GLFW.GLFW_KEY_KP_ENTER){
                try{int value=Math.max(1,Math.min(500,Integer.parseInt(numericInput)));if(focused.name.equals("BoatFly"))Fly.boatSpeed=Math.min(100,value);else Fly.speed=value;}catch(NumberFormatException ignored){}
                editingNumber=false;return true;
            }
            if(keyCode==GLFW.GLFW_KEY_BACKSPACE&& !numericInput.isEmpty()){numericInput=numericInput.substring(0,numericInput.length()-1);return true;}
            return true;
        }
        if(searchActive){
            if(keyCode==GLFW.GLFW_KEY_ESCAPE){searchActive=false;return true;}
            if(keyCode==GLFW.GLFW_KEY_BACKSPACE&&!search.isEmpty()){search=search.substring(0,search.length()-1);moduleScroll=0;return true;}
            if(keyCode==GLFW.GLFW_KEY_ENTER){searchActive=false;return true;}
        }
        return super.keyPressed(input);
    }
    @Override public boolean charTyped(CharInput input){
        char chr=(char)input.codepoint();
        if(editingNumber){if(chr>='0'&&chr<='9'&&numericInput.length()<3)numericInput+=chr;return true;}
        if(searchActive&&chr>=32&&chr<127&&search.length()<32){search+=chr;moduleScroll=0;return true;}
        return super.charTyped(input);
    }
    @Override public boolean shouldPause(){return false;}
}

