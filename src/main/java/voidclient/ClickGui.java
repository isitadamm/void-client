package voidclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import java.util.*;
import org.lwjgl.glfw.GLFW;

/** Three selectable layouts; a module is selected with its card and configured in the right pane. */
public class ClickGui extends Screen {
    private static final String[] CATS = {"All", "Combat", "Movement", "Render", "Fly", "Player", "Protection", "Base Guard"};
    private static final String[] THEMES = {"Adam Workspace", "Compact", "Classic"};
    private int selected, theme, moduleScroll, playerScroll;
    private Module focused;
    private String search="", numericInput="";
    private boolean searchActive, waitingForBind, waitingForCrystalBind, editingNumber;

    ClickGui() { super(Text.literal("Adam Module Control")); }
    private int x() { return Math.max(8, width / 2 - Math.min(560, (width - 24) / 2)); }
    private int y() { return Math.max(8, height / 2 - Math.min(310, (height - 24) / 2)); }
    private int w() { return Math.min(1120, width - 16); }
    private int h() { return Math.min(620, height - 16); }
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private int accent() { return theme == 0 ? 0xFFCADC39 : theme == 1 ? 0xFF168CB8 : 0xFF24C18A; }
    private List<Module> modules() { return Modules.ALL.stream()
        .filter(m -> selected==0 || m.category.equals(CATS[selected]))
        .filter(m -> search.isBlank() || m.name.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
            || m.info.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList(); }
    private static String on(boolean v) { return v ? "ON" : "OFF"; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fill(0, 0, width, height, 0xB0000000);
    }

    @Override public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        int x=x(), y=y(), w=w(), h=h(), a=accent();
        int edge = theme == 0 ? 0xFF30343C : theme == 1 ? 0xFF14191F : 0xFF16815F;
        c.fill(x-1,y-1,x+w+1,y+h+1,edge); c.fill(x,y,x+w,y+h,theme==1?0xF10A0D10:0xF0181B20);
        c.fill(x,y,x+w,y+48,theme==1?0xFF090B0D:0xFF191D24);
        c.drawText(textRenderer,"ADAM",x+16,y+9,theme==0?0xFF62C9F2:0xFFFFFFFF,true);
        c.drawText(textRenderer,"MODULE CONTROL",x+16,y+27,0xFF9AA1AC,false);
        c.fill(x+w-150,y+8,x+w-18,y+39,theme==0?0xFF252A20:0xFF20252C);
        c.drawCenteredTextWithShadow(textRenderer,"Theme: "+THEMES[theme],x+w-84,y+19,a);

        int side=Math.max(112,Math.min(170,w/5)), right=Math.max(220,Math.min(320,w/3));
        int sy=y+58, bodyH=h-76;
        c.fill(x+8,sy,x+side,sy+bodyH,0xFF1B1F26);
        c.drawText(textRenderer,"WORKSPACE",x+20,sy+12,theme==0?0xFF59BDE9:a,false);
        for(int i=0;i<CATS.length;i++){
            int ry=sy+34+i*29;
            if(i==selected){c.fill(x+14,ry,x+side-8,ry+25,theme==0?0xFF282D24:0xFF26302F);c.fill(x+14,ry,x+17,ry+25,a);}
            c.drawText(textRenderer,CATS[i],x+24,ry+8,i==selected?0xFFFFFFFF:0xFF9DA4AE,false);
        }

        int mainX=x+side+18, rightX=x+w-right-12, mainW=rightX-mainX-12;
        c.fill(mainX,sy,mainX+mainW,sy+62,0xFF1C2027);
        c.drawText(textRenderer,"YOUR MODULE DESK",mainX+14,sy+11,a,false);
        c.drawText(textRenderer,CATS[selected],mainX+14,sy+29,0xFFFFFFFF,true);
        c.drawText(textRenderer,"Select a module to configure it",mainX+14,sy+46,0xFF9DA4AE,false);
        c.fill(mainX+2,sy+69,mainX+mainW-2,sy+94,searchActive?0xFF050607:0xFF0B0D10);
        c.drawText(textRenderer,search.isEmpty()?"Search any module...":"Search: "+search+(searchActive?"_":""),mainX+10,sy+78,search.isEmpty()?0xFF777E89:0xFFE6E8EB,false);
        int listY=sy+102, cardW=(mainW-12)/2, cardH=48, gap=8, rows=Math.max(1,(bodyH-162)/(cardH+gap));
        List<Module> list=modules(); moduleScroll=Math.max(0,Math.min(moduleScroll,Math.max(0,list.size()-rows*2)));
        for(int i=moduleScroll;i<list.size() && i<moduleScroll+rows*2;i++){
            Module m=list.get(i); int local=i-moduleScroll, cx=mainX+(local%2)*(cardW+8), cy=listY+(local/2)*(cardH+gap);
            c.fill(cx,cy,cx+cardW,cy+cardH,m==focused?0xFF282D24:0xFF20242B);
            c.fill(cx,cy,cx+2,cy+cardH,m==focused?a:0xFF343942);
            c.drawText(textRenderer,m.name,cx+10,cy+7,0xFFFFFFFF,false);
            c.drawText(textRenderer,m.enabled?"ACTIVE":"INACTIVE",cx+10,cy+27,m.enabled?a:0xFF9299A4,false);
            int sw=cx+cardW-48; c.fill(sw,cy+15,sw+38,cy+32,m.enabled?a:0xFF51443D);
            c.fill(sw+(m.enabled?21:3),cy+18,sw+(m.enabled?34:16),cy+29,0xFFF4F4F4);
        }
        c.drawText(textRenderer,"Click a card to select · switch to toggle",mainX+4,sy+bodyH-18,0xFF9DA4AE,false);

        c.fill(rightX,sy,x+w-8,sy+bodyH,0xFF1C2027);
        c.drawText(textRenderer,"MODULE PREVIEW",rightX+14,sy+12,0xFF9DA4AE,false);
        if(focused==null){c.drawText(textRenderer,"Choose a module",rightX+14,sy+38,0xFFFFFFFF,true);c.drawText(textRenderer,"Settings appear here.",rightX+14,sy+58,0xFF9DA4AE,false);}
        else {
            c.drawText(textRenderer,focused.name,rightX+14,sy+36,0xFFFFFFFF,true);
            c.drawText(textRenderer,textRenderer.trimToWidth(focused.info,right-36),rightX+14,sy+54,0xFF9DA4AE,false);
            int cfgY=sy+84;
            drawSettings(c,mx,my,rightX+12,cfgY,right-32,sy+bodyH-60);
            String bind=waitingForBind?"Press a key · Esc clears":"Bind: "+(focused.keyCode<0?"Not bound":GLFW.glfwGetKeyName(focused.keyCode,0));
            if(bind.endsWith("null"))bind="Bind: Key "+focused.keyCode;
            row(c,rightX+12,sy+bodyH-49,right-32,bind,waitingForBind);
        }
        c.drawText(textRenderer,"Right Shift · close",x+14,y+h-14,0xFF9DA4AE,false);
    }

    private void row(DrawContext c,int x,int y,int w,String label,boolean enabled){
        c.fill(x,y,x+w,y+23,enabled?0xFF343B28:0xFF252A31);
        c.drawText(textRenderer,textRenderer.trimToWidth(label,w-12),x+7,y+7,0xFFE6E8EB,false);
    }

    private void drawSettings(DrawContext c,int mx,int my,int rx,int cy,int rw,int bottom){
        Module m=focused; int row=0;
        if(m.name.equals("FriendProtection")){
            c.drawText(textRenderer,"ONLINE PLAYERS · click to protect",rx,cy,accent(),false); cy+=18;
            var players=client.world==null?List.<PlayerEntity>of():client.world.getPlayers().stream().filter(p->p!=client.player).toList();
            playerScroll=Math.max(0,Math.min(playerScroll,Math.max(0,players.size()-Math.max(1,(bottom-cy)/25))));
            for(int i=playerScroll;i<players.size()&&cy+23<bottom;i++,cy+=25){PlayerEntity p=players.get(i);row(c,rx,cy,rw,p.getName().getString()+"  "+on(Modules.isFriend(p)),Modules.isFriend(p));}
            if(players.isEmpty()) c.drawText(textRenderer,"No other players are online",rx,cy+4,0xFF9DA4AE,false);
            return;
        }
        if(m.name.equals("BlockESP")){
            row(c,rx,cy+row++*27,rw,"Range: "+Esp.blockRange+" (click to cycle)",false);
            row(c,rx,cy+row++*27,rw,"Block list: "+Esp.targets.size()+" selected (open block picker)",false);
            row(c,rx,cy+row++*27,rw,"Tracers: "+on(Esp.blockTracers),Esp.blockTracers); return;
        }
        if(m.name.equals("EntityESP")){
            row(c,rx,cy+row++*27,rw,"Players: "+on(Esp.players),Esp.players);
            row(c,rx,cy+row++*27,rw,"Mobs: "+on(Esp.mobs),Esp.mobs);
            row(c,rx,cy+row++*27,rw,"Range: "+Esp.entityRange+" (click to cycle)",false); return;
        }
        if(m.name.equals("HealthTags")){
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
            row(c,rx,cy,rw,"Mode: Normal Xray · blocks hidden, ores visible",true);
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
        double mx=click.x(),my=click.y();int button=click.button();int x=x(),y=y(),w=w(),h=h(),side=Math.max(112,Math.min(170,w/5)),right=Math.max(220,Math.min(320,w/3));
        if(waitingForBind||waitingForCrystalBind)return true;
        int sy=y+58,bodyH=h-76,mainX=x+side+18,rightX=x+w-right-12,mainW=rightX-mainX-12;
        if(in(mx,my,x+w-150,y+8,132,31)){theme=(theme+1)%THEMES.length;return true;}
        for(int i=0;i<CATS.length;i++)if(in(mx,my,x+14,sy+34+i*29,side-22,25)){selected=i;moduleScroll=0;focused=null;return true;}
        if(in(mx,my,mainX+2,sy+69,mainW-4,25)){searchActive=true;editingNumber=false;return true;}
        searchActive=false;
        int cardW=(mainW-12)/2,cardH=48,gap=8,listY=sy+102,rows=Math.max(1,(bodyH-162)/(cardH+gap));
        List<Module> list=modules();
        for(int i=moduleScroll;i<list.size()&&i<moduleScroll+rows*2;i++){
            int local=i-moduleScroll,cx=mainX+(local%2)*(cardW+8),cy=listY+(local/2)*(cardH+gap);
            if(in(mx,my,cx,cy,cardW,cardH)){Module m=list.get(i);focused=m;editingNumber=false;if(mx>=cx+cardW-52)m.toggle();return true;}
        }
        if(focused!=null&&in(mx,my,rightX+12,sy+bodyH-49,right-32,23)){waitingForBind=true;editingNumber=false;return true;}
        if(focused!=null&&in(mx,my,rightX+12,sy+84,right-32,bodyH-98)){
            int cy=sy+84+(int)(my-(sy+84))/27;String n=focused.name;
            if(n.equals("FriendProtection")&&client.world!=null){var ps=client.world.getPlayers().stream().filter(p->p!=client.player).toList();int idx=playerScroll+(int)(my-(sy+102))/25;if(idx>=0&&idx<ps.size())Modules.toggleFriend(ps.get(idx));return true;}
            if(n.equals("BlockESP")){if(cy==0){Esp.blockRange=Esp.blockRange>=512?32:Esp.blockRange+32;Esp.reset();}else if(cy==1)client.setScreen(new EspScreen(true,this));else if(cy==2)Esp.blockTracers=!Esp.blockTracers;return true;}
            if(n.equals("EntityESP")){if(cy==0)Esp.players=!Esp.players;else if(cy==1)Esp.mobs=!Esp.mobs;else if(cy==2)Esp.entityRange=Esp.entityRange>=512?32:Esp.entityRange+32;return true;}
            if(n.equals("HealthTags")){if(cy==0)Esp.healthPlayers=!Esp.healthPlayers;else if(cy==1)Esp.healthMobs=!Esp.healthMobs;else if(cy==2)Esp.healthSize=Esp.healthSize>=3?0.5f:Esp.healthSize+0.5f;return true;}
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
        int x=x(),w=w(),side=Math.max(112,Math.min(170,w/5)),right=Math.max(220,Math.min(320,w/3));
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

