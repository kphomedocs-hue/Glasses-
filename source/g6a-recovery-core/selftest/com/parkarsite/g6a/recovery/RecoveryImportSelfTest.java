package com.parkarsite.g6a.recovery;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.util.*;

public final class RecoveryImportSelfTest {
    private static final ZoneId ZONE=ZoneId.of("Asia/Kolkata");
    private static final long TIME=1791705600000L;
    private static final byte[] JPEG={ (byte)0xff,(byte)0xd8,(byte)0xff,1,2,3,(byte)0xff,(byte)0xd9};
    private static int assertions=0;

    public static void main(String[] args)throws Exception{
        if(args.length==4 && args[0].equals("abrupt-worker")) {
            Path root=Path.of(args[1]);
            RecoveryImportStore.Barrier barrier=RecoveryImportStore.Barrier.valueOf(args[2]);
            String opaqueId=args[3];
            RecoveryImportStore s=new RecoveryImportStore(root,ZONE);
            var t=s.prepare(opaqueId,TIME);
            s.execute(t,JPEG.length,out->out.write(JPEG),at->{
                if(at==barrier) Runtime.getRuntime().halt(37);
            });
            throw new AssertionError("Worker failed to terminate abruptly");
        }
        testSuccessAndRepeatedOpen();
        testPrepareThenReopen();
        testErrorBeforeFetchDoesNotConsume();
        for(RecoveryImportStore.Barrier b:RecoveryImportStore.Barrier.values())testCrashAt(b);
        for(RecoveryImportStore.Barrier b:RecoveryImportStore.Barrier.values())testAbruptProcessExit(b);
        testLengthMismatchCannotRetry();
        testRejectedJpegCannotRetry();
        testRemoteReadFailureCannotRetry();
        testCorruptionNeverPromotes();
        testReceiptCorruptionFailsClosed();
        testMultiEntryReservesUniqueOrdinals();
        testPartDoesNotGoAwayOnRestart();
        testNoRawIdentityInPersistence();
        withStore("bad-day",(s,p)->{
            var ticket=s.prepare(id("date"),TIME);
            Files.writeString(p.resolve(".transactions/"+ticket.opaqueId()+".txn"),
                "TXN1\t"+ticket.opaqueId()+"\t2026-02-31/0001.jpg\tPREPARED\t0\t-\n");
            try{s.prepare(id("other"),TIME);throw new AssertionError("impossible day");}
            catch(IOException expected){}
        });
        withStore("late-part",(store,p)->{
            var t=store.prepare(id("late"),TIME);
            Path part=p.resolve(".quarantine/"+t.opaqueId()+".part");
            throwsFailure(()->store.execute(t,JPEG.length,out->{throw new AssertionError("late read");},at->{
                if(at==RecoveryImportStore.Barrier.AFTER_FETCH_MARK)Files.writeString(part,"preserve");
            }),"unexpected partial before source");
            check(Files.readString(part).equals("preserve"),"never truncate a late partial");
        });
        withStore("duplicate-slot",(store,p)->{
            var first=store.prepare(id("first"),TIME);
            var second=store.prepare(id("second"),TIME);
            Path row=p.resolve(".transactions/"+second.opaqueId()+".txn");
            Files.writeString(row,Files.readString(row).replace(second.relativePath(),first.relativePath()));
            throwsFailure(()->store.execute(first,JPEG.length,out->{throw new AssertionError("duplicate read");},at->{}),
                "conflicting daily reservation");
            throwsFailure(store::recover,"duplicate reservation during recovery");
        });
        withStore("collision",(s,p)->{
            var t=s.prepare(id("collision"),TIME);
            Path dest=p.resolve(t.relativePath());
            Files.createDirectories(dest.getParent());
            Files.writeString(dest,"existing");
            throwsFailure(()->s.execute(t,JPEG.length,out->{throw new AssertionError("read before collision check");},at->{}),"occupied target");
            check(Files.readString(dest).equals("existing"),"preserve occupied final");
        });
        withStore("orphan",(s,p)->{
            String key=id("orphan");
            Path receipt=p.resolve(".receipts/"+key+".receipt");
            Files.writeString(receipt,"conflict");
            throwsFailure(()->s.prepare(key,TIME),"orphan receipt blocks duplicate");
            throwsFailure(s::recover,"orphan receipt must not appear empty");
            Files.delete(receipt);
            var t=s.prepare(key,TIME);
            Path pending=p.resolve(".transactions/"+key+".txn.next");
            Files.writeString(pending,"pending");
            throwsFailure(()->s.execute(t,JPEG.length,out->{throw new AssertionError("unresolved write");},at->{}),"pending metadata");
            check(Files.readString(pending).equals("pending"),"pending write preserved");
        });
        withStore("missing-receipt",(s,p)->{
            String key=id("missing");
            s.execute(s.prepare(key,TIME),JPEG.length,out->out.write(JPEG),at->{});
            Path rec=p.resolve(".receipts/"+key+".receipt");
            Files.delete(rec);
            check(s.recover().get(0).disposition()==RecoveryImportStore.Disposition.MANUAL_REVIEW
                &&!Files.exists(rec),"missing committed receipt requires review");
        });
        withStore("duplicate-part",(s,p)->{
            String key=id("dup");
            s.execute(s.prepare(key,TIME),JPEG.length,out->out.write(JPEG),at->{});
            Files.write(p.resolve(".quarantine/"+key+".part"),JPEG);
            check(!s.isCommittedAndIntact(key),"extra partial blocks clean receipt");
        });
        System.out.println("PASS G6A CONSUMPTIVE RECOVERY SELFTEST assertions="+assertions);
    }
    private static void testSuccessAndRepeatedOpen()throws Exception{
        withStore("success",(s,p)->{
            String id=id("success");
            var t=s.prepare(id,TIME);
            var done=s.execute(t,JPEG.length,out->out.write(JPEG),ignored->{});
            check(done.state()==RecoveryImportStore.State.COMMITTED,"success state");
            check(s.isCommittedAndIntact(id),"success integrity");
            var r=new RecoveryImportStore(p,ZONE);
            check(r.isCommittedAndIntact(id),"restart integrity");
            check(r.recover().get(0).disposition()==RecoveryImportStore.Disposition.COMPLETE,"restart verified");
            throwsFailure(()->r.execute(t,JPEG.length,out->{throw new AssertionError("duplicate byte read");},ignored->{}),"duplicate blocked");
        });
    }
    private static void testPrepareThenReopen()throws Exception{
        withStore("prepared",(s,p)->{
            String id=id("prepared");
            var t=s.prepare(id,TIME);
            var r=new RecoveryImportStore(p,ZONE);
            check(r.recover().get(0).disposition()==RecoveryImportStore.Disposition.NOT_FETCHED,"prepared no read");
            check(r.prepare(id,TIME).relativePath().equals(t.relativePath()),"prepare stable");
        });
    }
    private static void testErrorBeforeFetchDoesNotConsume()throws Exception{
        withStore("precheck",(s,p)->{
            String id=id("precheck");var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,0,out->{throw new AssertionError("invalid length must not invoke source");},ignored->{}),"invalid length blocks");
            check(s.recover().get(0).disposition()==RecoveryImportStore.Disposition.NOT_FETCHED,"precheck no GET marker");
        });
    }
    private static void testCrashAt(RecoveryImportStore.Barrier barrier)throws Exception{
        withStore("crash-"+barrier,(s,p)->{
            String id=id(barrier.name());var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,JPEG.length,out->out.write(JPEG),at->{if(at==barrier)throw new IOException("simulated process crash at "+barrier);}),"fault injected "+barrier);
            var r=new RecoveryImportStore(p,ZONE);
            var states=r.recover();check(states.size()==1,"one entry "+barrier);
            var actual=states.get(0).disposition();
            if(barrier==RecoveryImportStore.Barrier.AFTER_FETCH_MARK || barrier==RecoveryImportStore.Barrier.AFTER_PART_SYNC) {
                check(actual==RecoveryImportStore.Disposition.REMOTE_UNCERTAIN,"uncertain after "+barrier);
                check(!r.isCommittedAndIntact(id),"no phantom complete "+barrier);
                throwsFailure(()->r.execute(t,JPEG.length,out->{throw new AssertionError("must not reread");},ignored->{}),"no automatic retrigger "+barrier);
            }else{
                check(actual==RecoveryImportStore.Disposition.LOCAL_RECOVERED||actual==RecoveryImportStore.Disposition.COMPLETE,"local recovery "+barrier);
                check(r.isCommittedAndIntact(id),"recovered bytes and receipt "+barrier);
                throwsFailure(()->r.execute(t,JPEG.length,out->{throw new AssertionError("must not reread");},ignored->{}),"no retrigger recovered "+barrier);
            }
        });
    }
    /** Separate JVM exits with Runtime.halt, bypassing normal shutdown and exception handlers. */
    private static void testAbruptProcessExit(RecoveryImportStore.Barrier barrier)throws Exception{
        withStore("halt-"+barrier,(s,p)->{
            String opaqueId=id("abrupt-"+barrier);
            String java=Path.of(System.getProperty("java.home"),"bin","java").toString();
            Process worker=new ProcessBuilder(java,"-cp",System.getProperty("java.class.path"),
                RecoveryImportSelfTest.class.getName(),"abrupt-worker",p.toString(),barrier.name(),opaqueId)
                .redirectErrorStream(true).start();
            int exit=worker.waitFor();
            check(exit==37,"intentional hard JVM termination "+barrier+" (exit="+exit+")");
            var recovered=new RecoveryImportStore(p,ZONE);
            var records=recovered.recover();
            check(records.size()==1,"hard-stop single transaction "+barrier);
            var state=records.get(0).disposition();
            if(barrier==RecoveryImportStore.Barrier.AFTER_FETCH_MARK||
                    barrier==RecoveryImportStore.Barrier.AFTER_PART_SYNC){
                check(state==RecoveryImportStore.Disposition.REMOTE_UNCERTAIN,"hard-stop uncertain "+barrier);
                check(!recovered.isCommittedAndIntact(opaqueId),"hard-stop no false receipt "+barrier);
            }else{
                check(state==RecoveryImportStore.Disposition.LOCAL_RECOVERED||
                      state==RecoveryImportStore.Disposition.COMPLETE,"hard-stop local recovery "+barrier);
                check(recovered.isCommittedAndIntact(opaqueId),"hard-stop recovered receipt "+barrier);
            }
        });
    }
    private static void testLengthMismatchCannotRetry()throws Exception{
        withStore("short",(s,p)->{
            String id=id("short");var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,JPEG.length+1,out->out.write(JPEG),ignored->{}),"short read failure");
            var r=new RecoveryImportStore(p,ZONE);
            check(r.recover().get(0).disposition()==RecoveryImportStore.Disposition.REMOTE_UNCERTAIN,"short remains uncertain");
            check(Files.exists(p.resolve(".quarantine").resolve(id+".part")),"partial preserved");
        });
    }
    private static void testRejectedJpegCannotRetry()throws Exception{
        withStore("badjpg",(s,p)->{
            String id=id("badjpg");var t=s.prepare(id,TIME);
            byte[] bad={1,2,3,4,5,6,7,8};
            throwsFailure(()->s.execute(t,bad.length,out->out.write(bad),ignored->{}),"JPG validation blocks");
            check(s.recover().get(0).disposition()==RecoveryImportStore.Disposition.REMOTE_UNCERTAIN,"bad JPG uncertain");
        });
    }
    private static void testRemoteReadFailureCannotRetry()throws Exception{
        withStore("io",(s,p)->{
            String id=id("io");var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,JPEG.length,out->{out.write(JPEG,0,3);throw new IOException("network died");},ignored->{}),"mid-stream error");
            var r=new RecoveryImportStore(p,ZONE);
            check(r.recover().get(0).disposition()==RecoveryImportStore.Disposition.REMOTE_UNCERTAIN,"read error uncertain");
            throwsFailure(()->r.execute(t,JPEG.length,out->out.write(JPEG),ignored->{}),"no second GET");
        });
    }
    private static void testCorruptionNeverPromotes()throws Exception{
        withStore("corrupt",(s,p)->{
            String id=id("corrupt");var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,JPEG.length,out->out.write(JPEG),at->{if(at==RecoveryImportStore.Barrier.AFTER_VERIFIED_JOURNAL)throw new IOException("crash");}),"verified crash");
            Files.write(p.resolve(".quarantine").resolve(id+".part"),new byte[]{1,2,3},StandardOpenOption.TRUNCATE_EXISTING);
            var r=new RecoveryImportStore(p,ZONE);
            check(r.recover().get(0).disposition()==RecoveryImportStore.Disposition.MANUAL_REVIEW,"corrupt local not committed");
            check(!r.isCommittedAndIntact(id),"corrupt not complete");
        });
    }
    private static void testReceiptCorruptionFailsClosed()throws Exception{
        withStore("receipt-corruption",(s,p)->{
            String id=id("receipt-corruption");var t=s.prepare(id,TIME);
            s.execute(t,JPEG.length,out->out.write(JPEG),ignored->{});
            Files.writeString(p.resolve(".receipts").resolve(id+".receipt"),"corrupt",StandardOpenOption.TRUNCATE_EXISTING);
            check(!s.isCommittedAndIntact(id),"corrupt receipt fails check");
            throwsFailure(()->s.recover(),"corrupt existing receipt refuses overwrite");
        });
    }
    private static void testMultiEntryReservesUniqueOrdinals()throws Exception{
        withStore("numbering",(s,p)->{
            var a=s.prepare(id("a"),TIME);var b=s.prepare(id("b"),TIME);
            check(!a.relativePath().equals(b.relativePath()),"reserved filenames unique");
            check(a.relativePath().endsWith("0001.jpg"),"first number");
            check(b.relativePath().endsWith("0002.jpg"),"second number");
            check(s.prepare(id("a"),TIME).relativePath().equals(a.relativePath()),"idempotent reserve");
        });
    }
    private static void testPartDoesNotGoAwayOnRestart()throws Exception{
        withStore("quarantine",(s,p)->{
            String id=id("quarantine");var t=s.prepare(id,TIME);
            throwsFailure(()->s.execute(t,JPEG.length,out->{out.write(JPEG,0,2);throw new IOException("drop");},ignored->{}),"drop");
            Path part=p.resolve(".quarantine").resolve(id+".part");
            check(Files.exists(part),"part exists");
            new RecoveryImportStore(p,ZONE).recover();
            check(Files.exists(part),"recovery never deletes uncertain part");
        });
    }
    private static void testNoRawIdentityInPersistence()throws Exception{
        withStore("privacy",(s,p)->{
            String id=id("private/real/path.jpg");var t=s.prepare(id,TIME);
            s.execute(t,JPEG.length,out->out.write(JPEG),ignored->{});
            try(var files=Files.walk(p)){
                for(Path file:(Iterable<Path>)files.filter(Files::isRegularFile)::iterator){
                    String name=file.getFileName().toString();
                    if(name.equals(".single-writer.lock")||name.endsWith(".jpg"))continue;
                    String contents=Files.readString(file);
                    check(!contents.contains("private/real/path.jpg"),"private remote path not persisted");
                }
            }
        });
    }
    private static String id(String s)throws Exception {
        MessageDigest m=MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(m.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
    private interface Experiment {void run(RecoveryImportStore s,Path p)throws Exception;}
    private static void withStore(String scenario,Experiment run)throws Exception{
        Path root=Files.createTempDirectory("g6a-recovery-"+scenario+"-");
        try{run.run(new RecoveryImportStore(root,ZONE),root);}finally{try(var paths=Files.walk(root)){
            paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException e){throw new UncheckedIOException(e);}});
        }}
    }
    private interface Throwing {void run()throws Exception;}
    private static void throwsFailure(Throwing f,String note)throws Exception{boolean failed=false;try{f.run();}catch(Exception expected){failed=true;}check(failed,note);}
    private static void check(boolean yes,String note){assertions++;if(!yes)throw new AssertionError(note);}
}
