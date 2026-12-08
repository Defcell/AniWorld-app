package de.aniworld.tv;

public final class UpdatePolicySmokeTest {
    private static final String HASH="ab".repeat(32);
    private static final String BASE="https://github.com/Defcell/AniWorld-app/releases/download/v1.0.3/";
    private static UpdatePolicy.Candidate build(String variant,String pkg,long version,String file,String hash,int sdk){
        return new UpdatePolicy.Candidate(variant,pkg,version,"1.0.3",sdk,BASE+file,hash,100_000_000L,"");
    }
    private static void expect(boolean expected,boolean actual){if(expected!=actual)throw new AssertionError("Expected "+expected+", got "+actual);}
    public static void main(String[] args) {
        for(String variant:new String[]{"webview","firetv32","firetv64","mobile32","mobile64"}) {
            String pkg=variant.startsWith("mobile")?"de.aniworld.mobile":"de.aniworld.tv";
            int sdk=variant.startsWith("mobile")?35:23;
            UpdatePolicy.Candidate c=build(variant,pkg,9,UpdatePolicy.assetName(variant),HASH,sdk);
            expect(true,UpdatePolicy.valid(c,variant,pkg,8,35));
            expect(false,UpdatePolicy.valid(c,variant,pkg,9,35));
            expect(false,UpdatePolicy.valid(c,"unrelated",pkg,8,35));
            expect(false,UpdatePolicy.valid(c,variant,"de.example.other",8,35));
            expect(false,UpdatePolicy.valid(build(variant,pkg,9,"other.apk",HASH,sdk),variant,pkg,8,35));
        }
        expect(false,UpdatePolicy.valid(build("mobile64","de.aniworld.mobile",9,UpdatePolicy.assetName("mobile64"),HASH,35),"mobile64","de.aniworld.mobile",8,34));
        expect(false,UpdatePolicy.valid(build("webview","de.aniworld.tv",9,UpdatePolicy.assetName("webview"),"bad",23),"webview","de.aniworld.tv",8,23));
        expect(false,UpdatePolicy.downloadUrl("https://github.com@evil.example/a.apk"));
        expect(false,UpdatePolicy.downloadUrl("http://github.com/a.apk"));
        expect(false,UpdatePolicy.downloadUrl("https://github.com.evil.example/a.apk"));
        expect(true,UpdatePolicy.downloadUrl("https://release-assets.githubusercontent.com/file?signature=valid"));
        System.out.println("Update matching passed for all five editions, package names, architectures, versions and trusted HTTPS hosts.");
    }
}
