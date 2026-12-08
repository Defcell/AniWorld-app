package de.aniworld.tv;

/** Direction hysteresis keeps the dock steady through tiny scroll reversals and page restoration. */
final class DockScrollState {
    private float previous=Float.NaN, travel;
    private int direction;
    private boolean compact;
    boolean update(float y,boolean user) {
        y=Math.max(0,y);
        if(Float.isNaN(previous)||!user){previous=y;travel=0;direction=0;return compact;}
        float delta=y-previous;previous=y;
        if(y<24){compact=false;travel=0;direction=0;return false;}
        if(Math.abs(delta)<.5f)return compact;
        int next=delta>0?1:-1;
        if(next!=direction){travel=0;direction=next;}
        travel+=Math.abs(delta);
        if(next>0&&y>72&&travel>=28){compact=true;travel=0;}
        if(next<0&&travel>=16){compact=false;travel=0;}
        return compact;
    }
    void reset(){previous=Float.NaN;travel=0;direction=0;compact=false;}
    boolean isCompact(){return compact;}
}
