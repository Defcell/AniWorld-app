package de.aniworld.tv;

public final class DockScrollSmokeTest {
    static void expect(boolean expected,boolean actual){if(expected!=actual)throw new AssertionError("Expected "+expected+", got "+actual);}
    public static void main(String[] args){
        DockScrollState s=new DockScrollState();expect(false,s.update(0,false));
        expect(false,s.update(40,true));expect(true,s.update(100,true));
        expect(true,s.update(99,true));expect(true,s.update(101,true));
        expect(false,s.update(75,true));
        s.reset();expect(false,s.update(600,false));expect(false,s.update(601,true));expect(true,s.update(650,true));
        expect(true,s.update(400,false));expect(false,s.update(375,true));
        expect(false,s.update(-25,true));
        s.reset();expect(false,s.isCompact());
        System.out.println("Scroll hysteresis, direction changes, overscroll and restored pages passed.");
    }
}
