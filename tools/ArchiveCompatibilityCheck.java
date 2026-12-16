import com.parkarsite.g1.workflow.MixedMediaRecoveryStore;
import com.parkarsite.g1.workflow.MixedMediaRecoveryStore.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Compile this driver separately with each version. The two stores never share a JVM. */
public final class ArchiveCompatibilityCheck {
    private static final ZoneId HOME=ZoneId.of("Asia/Kolkata");
    private static final long SEEN=Instant.parse("2026-10-12T18:31:00Z").toEpochMilli();
    private static final String[] MODES={"PREPARED","AFTER_FETCH_MARK","MID_STREAM","AFTER_PART_SYNC",
        "AFTER_VERIFIED_JOURNAL","AFTER_FINAL_MOVE","AFTER_RECEIPT","COMMITTED"};
    private static String id(int index){return String.format(Locale.ROOT,"%064x",index);}
    private static void require(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static byte[] bytes(Kind kind){
        if(kind==Kind.JPG)return new byte[]{-1,-40,-1,42,-1,-39};
        if(kind==Kind.MP4)return new byte[]{0,0,0,8,'f','t','y','p',0,0,0,8,'m','d','a','t'};
        byte[] data=new byte[36];
        for(int i=0;i<4;i++)data[i]=(byte)"OggS".charAt(i);
        for(int i=0;i<8;i++)data[28+i]=(byte)"OpusHead".charAt(i);
        return data;
    }
    private static final class Stop extends IOException {}
    private static void write(Path root)throws Exception{
        var store=new MixedMediaRecoveryStore(root,HOME);
        int i=0;
        for(Kind kind:Kind.values())for(String mode:MODES){
            var ticket=store.prepare(id(++i),kind,SEEN,0);
            if(mode.equals("PREPARED"))continue;
            byte[] sample=bytes(kind);
            try{
                store.execute(ticket,sample.length,out->{
                    if(mode.equals("MID_STREAM")){out.write(sample,0,3);throw new Stop();}
                    out.write(sample);
                },step->{if(step.name().equals(mode))throw new Stop();});
                require(mode.equals("COMMITTED"),"missed barrier: "+mode);
            }catch(Stop expected){require(!mode.equals("COMMITTED"),"unexpected interruption");}
        }
    }
    private static void upgrade(Path root)throws Exception{
        var store=new MixedMediaRecoveryStore(root,ZoneId.of("America/Los_Angeles"));
        Map<String,Recovery> results=new HashMap<>();
        for(var result:store.recover())require(results.put(result.opaqueId(),result.outcome())==null,"duplicate");
        require(results.size()==24,"lost rows");
        int i=0;
        for(Kind kind:Kind.values())for(String mode:MODES){
            String key=id(++i);
            var t=store.prepare(key,kind,SEEN,0);
            require(t.relativePath().startsWith(String.format(Locale.ROOT,"2026-10-13/%04d.",i)),"renumbered");
            Recovery expected=switch(mode){
                case "COMMITTED" -> Recovery.COMPLETE;
                case "PREPARED" -> Recovery.NOT_FETCHED;
                case "AFTER_FETCH_MARK","MID_STREAM","AFTER_PART_SYNC" -> Recovery.REMOTE_UNCERTAIN;
                default -> Recovery.LOCAL_RECOVERED;
            };
            require(results.get(key)==expected,kind+" "+mode+" classified incorrectly");
            Path part=root.resolve(".mixed-parts/"+key+".part");
            if(expected==Recovery.COMPLETE||expected==Recovery.LOCAL_RECOVERED){
                require(store.committedAndIntact(key),"lost receipt");
                require(Arrays.equals(bytes(kind),Files.readAllBytes(root.resolve(t.relativePath()))),"changed bytes");
                require(Files.readString(root.resolve(".mixed-receipts/"+key+".receipt")).startsWith("MMRECEIPT2\t"),"receipt migrated");
            }else if(mode.equals("MID_STREAM")||mode.equals("AFTER_PART_SYNC")){
                require(Arrays.equals(Files.readAllBytes(part),mode.equals("MID_STREAM")?
                    Arrays.copyOf(bytes(kind),3):bytes(kind)),"lost staged bytes");
            }else require(Files.notExists(part),"unexpected staged file");
            if(expected!=Recovery.NOT_FETCHED){
                try{store.execute(t,bytes(kind).length,out->{throw new AssertionError("replay");},step->{});
                    throw new AssertionError("accepted replay");}catch(IOException required){}
            }
            require(Files.readString(root.resolve(".mixed-journals/"+key+".txn")).startsWith("MM2\t"),"journal migrated");
        }
        var current=new MixedMediaRecoveryStore(root,HOME);
        var next=current.prepare(id(25),Kind.JPG,SEEN,0);
        require(next.relativePath().equals("2026-10-13/0025.jpg"),"number reuse");
        current.execute(next,bytes(Kind.JPG).length,out->out.write(bytes(Kind.JPG)),step->{});
        require(Files.readString(root.resolve(".mixed-journals/"+id(25)+".txn")).startsWith("MM3\t"),"wrong new format");
        require(store.committedAndIntact(id(25)),"MM3 travel");
        var again=store.recover();
        require(again.size()==25&&again.stream().filter(r->r.outcome()==Recovery.COMPLETE).count()==13
            &&again.stream().filter(r->r.outcome()==Recovery.REMOTE_UNCERTAIN).count()==9
            &&again.stream().filter(r->r.outcome()==Recovery.NOT_FETCHED).count()==3,"second open changed outcome");
    }
    private static void downgrade(Path root)throws Exception{
        var old=new MixedMediaRecoveryStore(root,HOME);
        try{old.recover();throw new AssertionError("MM2 misread MM3");}catch(IOException required){}
        try{old.prepare(id(26),Kind.JPG,SEEN,0);throw new AssertionError("MM2 allocated new slot");}
        catch(IOException required){}
    }
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[1]);
        switch(args[0]){
            case "write" -> write(root);
            case "upgrade" -> upgrade(root);
            case "downgrade" -> downgrade(root);
            default -> throw new IllegalArgumentException();
        }
    }
}
