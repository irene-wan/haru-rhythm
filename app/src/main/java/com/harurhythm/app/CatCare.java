package com.harurhythm.app;

import android.content.Context;
import android.content.SharedPreferences;

/** A finite keepsake shelf, not a daily meter. This is the only store the companion writes.
 * No clocks, identifiers, visit streaks, journal keys, consumables, or penalties. */
final class CatCare {
    private static final String PREF="waterlane_companion", KEY="memories_v1",LAST="previous_game_action_v1",ALBUM="postcards_v1";
    static final class Food {
        final String id,label,hint,memory; final int bit,color;
        Food(String id,String label,String hint,String memory,int bit,int color){
            this.id=id;this.label=label;this.hint=hint;this.memory=memory;this.bit=bit;this.color=color;
        }
    }
    static final Food SALMON=new Food("salmon","연어 한 점","도톰한 살코기","연어를 맛본 날",1,0xffb25847);
    static final Food CHICKEN=new Food("chicken","닭고기 한입","결대로 찢은 닭살","닭고기를 나눈 날",2,0xff9b6839);
    static final Food KIBBLE=new Food("kibble","바삭한 사료","작고 바삭한 알갱이","사료를 오독오독 씹던 날",4,0xff806044);
    static Food[] foods(){return new Food[]{SALMON,CHICKEN,KIBBLE};}
    static Food food(String key){
        if(SALMON.id.equals(key))return SALMON;if(CHICKEN.id.equals(key))return CHICKEN;
        if(KIBBLE.id.equals(key))return KIBBLE;return null;
    }
    static int bit(String action,String foodKey){
        if("feed".equals(action)){Food food=food(foodKey);return food==null?0:food.bit;}
        if("pet".equals(action))return 8;if("play".equals(action))return 16;if("rest".equals(action))return 32;
        return 0;
    }
    /** Hand-authored two-beat stories. Hints point to a relationship, not a timer or a quota. */
    static final class Postcard {
        final int bit;final String icon,title,story,hint;
        Postcard(int bit,String icon,String title,String story,String hint){this.bit=bit;this.icon=icon;this.title=title;this.story=story;this.hint=hint;}
    }
    static final Postcard PICNIC=new Postcard(1,"yarn","실공 옆 도시락","데굴데굴 구르던 실공이 멈췄어요. 꼬리붓은 공 옆에 앉아 닭고기를 받아 먹었어요.","실공을 따라 달린 다음엔 닭고기 한입이 어울려요.");
    static final Postcard PURR=new Postcard(2,"salmon","연어빛 골골송","연어 향이 아직 남은 수염 옆으로 손이 닿자, 작은 골골 소리가 번져요.","좋아하는 간식을 알아낸 뒤, 그 간식을 주고 이마를 쓰다듬어 보세요.");
    static final Postcard NAP=new Postcard(4,"moon","물소리 낮잠","손바닥에 이마를 맡긴 꼬리붓이 자리를 잡았어요. 둘 사이엔 골목 물소리만 흘러요.","쓰다듬은 뒤 나란히 쉬면 골목이 한결 조용해져요.");
    static Postcard[] postcards(){return new Postcard[]{PICNIC,PURR,NAP};}
    static final class Snapshot {
        final int mask,count,level,last,album,cardCount;
        Snapshot(int bits,int previous,int cards){mask=bits&63;last=previous;album=cards&7;count=Integer.bitCount(mask);cardCount=Integer.bitCount(album);
            level=count==0?0:count<3?1:count<5||cardCount<2?2:3;}
        boolean canRest(){return count>=3;}
        boolean has(String action,String food){return (mask&bit(action,food))!=0;}
        boolean knowsFavorite(){return (mask&7)==7;}
        boolean has(Postcard card){return (album&card.bit)!=0;}
        String title(){return new String[]{"첫 만남","낯익은 이웃","곁을 내주는 사이","골목 단짝"}[level];}
        String bondLine(){return "친밀도 "+(level+1)+" · "+title();}
    }
    /** A fixed part of this character's personality, discovered by taste rather than random loot. */
    static boolean favorite(Context c,String key){return SALMON.id.equals(key)&&read(c).knowsFavorite();}
    static final class Change {
        final Snapshot before,after; final boolean accepted;
        Change(Snapshot before,Snapshot after,boolean accepted){this.before=before;this.after=after;this.accepted=accepted;}
        boolean discovered(){return after.count>before.count||after.album!=before.album;}
        String feedback(String action,String foodKey){
            if(!discovered())return "";
            for(Postcard card:postcards())if(!before.has(card)&&after.has(card))return "새 골목 엽서 · "+card.title;
            if(!before.knowsFavorite()&&after.knowsFavorite())return after.canRest()&&!before.canRest()?"꼬리붓은 연어를 좋아해요 · 나란히 쉬기도 열렸어요":"꼬리붓이 좋아하는 간식은 연어예요";
            if(!before.canRest()&&after.canRest())return "이제 꼬리붓과 나란히 쉴 수 있어요";
            Food food=food(foodKey);
            if("feed".equals(action)&&food!=null)return "함께한 기억 · "+food.memory;
            if("pet".equals(action))return "함께한 기억 · 처음 머리를 기댄 날";
            if("rest".equals(action))return "함께한 기억 · 나란히 쉰 날";
            return "함께한 기억 · 실공을 쫓던 날";
        }
    }
    static Snapshot read(Context c){SharedPreferences p=c.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        return new Snapshot(p.getInt(KEY,0),p.getInt(LAST,0),p.getInt(ALBUM,0));}
    static synchronized Change spendTime(Context c,String action,String foodKey){
        Snapshot before=read(c);int mark=bit(action,foodKey);
        if(mark==0||("rest".equals(action)&&!before.canRest()))return new Change(before,before,false);
        int cards=before.album;
        if(before.last==16&&mark==CHICKEN.bit)cards|=PICNIC.bit;
        if(before.knowsFavorite()&&before.last==SALMON.bit&&mark==8)cards|=PURR.bit;
        if(before.last==8&&mark==32)cards|=NAP.bit;
        Snapshot after=new Snapshot(before.mask|mark,mark,cards);
        if(after.mask!=before.mask||after.album!=before.album||after.last!=before.last){
            c.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().putInt(KEY,after.mask).putInt(LAST,after.last).putInt(ALBUM,after.album).apply();
        }
        return new Change(before,after,true);
    }
    private CatCare(){}
}
