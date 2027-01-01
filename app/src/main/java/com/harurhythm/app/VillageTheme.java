package com.harurhythm.app;

import android.content.Context;

/** Only the presentation changes. All themes read the same local journal and growth ledger. */
enum VillageTheme {
    A("a","찻집의 하루","햇살 드는 유자나무 찻집",0xfffaf9f2,0xff2c3a35,0xff394d69,0xffe9eee1,0xff566359),
    C("c","물빛 골목","하나둘 불이 켜지는 운하",0xffedf3f7,0xff172b43,0xff29486a,0xffdce9f1,0xff455c70),
    D("d","손바닥 마을","작은 섬을 잇는 산책길",0xfffcf5e7,0xff392f29,0xff594738,0xfff0e3c9,0xff665749);
    final String id,name,description; final int paper,ink,accent,wash,muted;
    VillageTheme(String id,String name,String desc,int paper,int ink,int accent,int wash,int muted){
        this.id=id;this.name=name;description=desc;this.paper=paper;this.ink=ink;this.accent=accent;this.wash=wash;this.muted=muted;
    }
    /** Waterlane is the sole active world. Preserve old settings for rollback, but no
     * longer use or overwrite them; the shared diary and growth ledger are untouched. */
    static VillageTheme current(Context c){return C;}
    /** Legacy call point retained for old source compatibility; retired worlds are not selectable. */
    @Deprecated void choose(Context c){}
}
