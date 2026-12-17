package com.parkarsite.g1.sitecapture;

import com.parkarsite.g1.workflow.MixedMediaRecoveryStore;
import com.parkarsite.g6a.recovery.RecoveryImportStore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicInteger;

/** Offline site-capture facade acceptance: no network, no glasses or APK. */
public final class OfflineCoreSelfTest {
    private static int checks;
    private static void must(boolean value,String reason) {
        checks++; if(!value)throw new AssertionError(reason);
    }
    private static final ZoneId ZONE=ZoneId.of("Asia/Kolkata");
    private static String identity(String name) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(name.getBytes(StandardCharsets.US_ASCII)));
    }
    private static byte[] jpg() {
        return new byte[]{(byte)255,(byte)216,(byte)255,12,34,(byte)255,(byte)217};
    }
    private static byte[] mp4() {
        return new byte[]{0,0,0,8,'f','t','y','p',0,0,0,8,'m','d','a','t'};
    }
    public static void main(String[] args) throws Exception {
        var root=Files.createTempDirectory("v4-production-offline");
        var facade=new SiteCaptureOfflineCore(root,ZONE);
        must(!facade.canReadRemoteMedia()&&!facade.canSyncFromGlasses()
                &&!facade.canConnectToGlasses(),"no capability to touch device");
        must(facade.whyCannotSync()==SiteCaptureOfflineCore.TransferBlock
            .ORIGINALS_NOT_PROVEN_TO_REMAIN_ON_GLASSES,"original-preservation veto immutable");
        var empty=facade.inspectAndRecoverLocalOnly();
        must(empty.verifiedFiles()==0&&empty.manualReview()==0,
            "empty local store is not fabricated media");
        must(empty.safeStatusCode().equals("LOCAL_ONLY_SAFE"),"empty local status");
        var storage=new MixedMediaRecoveryStore(root.resolve("KSiteCapture"),ZONE);
        var ticket=storage.prepare(identity("safe-jpg"),MixedMediaRecoveryStore.Kind.JPG,
            1760227200000L,1760140800000L);
        var completed=storage.execute(ticket,jpg().length,out->out.write(jpg()),at->{});
        must(storage.committedAndIntact(completed.opaqueId()),"source injected only by offline test");
        var pending=storage.prepare(identity("uncertain-mp4"),MixedMediaRecoveryStore.Kind.MP4,
            1760227200000L,1760140800000L);
        var reads=new AtomicInteger();
        try {
            storage.execute(pending,mp4().length,out->{reads.incrementAndGet();out.write(mp4());},
                barrier->{if(barrier==MixedMediaRecoveryStore.Barrier.AFTER_FETCH_MARK)
                    throw new IOException("synthetic stop before source");});
            throw new AssertionError("expected synthetic stop");
        }catch(IOException expected){}
        must(reads.get()==0,"no bytes read after early interruption");
        var beforeRestart=facade.inspectAndRecoverLocalOnly();
        must(beforeRestart.verifiedFiles()==1
            && beforeRestart.remotelyUncertain()==1
            && beforeRestart.mode()==SiteCaptureOfflineCore.Mode.REVIEW_REQUIRED,
            "remote uncertain file must remain in review");
        var reopened=new SiteCaptureOfflineCore(root,ZONE);
        var afterRestart=reopened.inspectAndRecoverLocalOnly();
        must(afterRestart.verifiedFiles()==1&&afterRestart.remotelyUncertain()==1,
            "fresh facade does not automatically retry remote transfer");
        must(reads.get()==0,"restart must not call byte source");

        // Invalid disk metadata is NOT silently called empty or complete.
        Files.writeString(root.resolve("KSiteCapture").resolve(".mixed-journals")
            .resolve(completed.opaqueId()+".txn"),"CORRUPTED",StandardCharsets.UTF_8);
        var corrupt=new SiteCaptureOfflineCore(root,ZONE).inspectAndRecoverLocalOnly();
        must(corrupt.safeStatusCode().equals("LOCAL_LEDGER_UNVERIFIED")
            &&corrupt.mode()==SiteCaptureOfflineCore.Mode.REVIEW_REQUIRED,
            "corrupt ledger fail closed");
        must(!facade.canReadRemoteMedia(),"no remote read after corrupted journal");
        // The shipping facade intentionally exposes no source or test permit objects.
        for(var method:SiteCaptureOfflineCore.class.getDeclaredMethods()) {
            var text=method.toGenericString();
            must(!text.contains("OneShotByteSource")
                    &&!text.contains("HostFixturePermit")
                    &&!text.contains("importSyntheticFixture"),
                "shipping-facing API must not expose byte source or fixture permit");
        }
        Path lost=Files.createTempDirectory("lost-identity");
        var data=new MixedMediaRecoveryStore(lost.resolve("KSiteCapture"),ZONE);
        String lostId=identity("lost");
        var t=data.prepare(lostId,MixedMediaRecoveryStore.Kind.JPG,1760227200000L,0);
        data.execute(t,jpg().length,out->out.write(jpg()),at->{});
        Files.delete(lost.resolve("KSiteCapture/.mixed-journals/"+lostId+".txn"));
        Files.delete(lost.resolve("KSiteCapture/.mixed-receipts/"+lostId+".receipt"));
        var unknown=new SiteCaptureOfflineCore(lost,ZONE).inspectAndRecoverLocalOnly();
        must(unknown.mode()==SiteCaptureOfflineCore.Mode.REVIEW_REQUIRED,"final-only archive looked empty");
        try{
            var again=data.prepare(lostId,MixedMediaRecoveryStore.Kind.JPG,1760227200000L,0);
            data.execute(again,jpg().length,out->{throw new AssertionError("unidentified final reread");},at->{});
            throw new AssertionError("orphan final was ignored");
        }catch(IOException expected){}
        must(Files.size(lost.resolve("KSiteCapture/"+t.relativePath()))==jpg().length,"orphan preserved");
        inspectLegacyArchive();
        System.out.println("V4-SITE-CAPTURE-OFFLINE PASS ("+checks+" assertions)");
    }
    private static void inspectLegacyArchive() throws Exception {
        Path root=Files.createTempDirectory("legacy-site-capture");
        Path archive=root.resolve("KSiteCapture");
        var legacy=new RecoveryImportStore(archive,ZONE);
        long seen=1760227200000L;
        var intact=legacy.prepare(identity("legacy-intact"),seen);
        legacy.execute(intact,jpg().length,out->out.write(jpg()),at->{});
        var prepared=legacy.prepare(identity("legacy-prepared"),seen);
        var interrupted=legacy.prepare(identity("legacy-interrupted"),seen);
        try {
            legacy.execute(interrupted,jpg().length,out->out.write(jpg()),at->{
                if(at==RecoveryImportStore.Barrier.AFTER_VERIFIED_JOURNAL)
                    throw new IOException("interrupted after verification");
            });
            throw new AssertionError("expected interruption");
        } catch(IOException expected) {}

        var uncertain=legacy.prepare(identity("legacy-uncertain"),seen);
        try {
            legacy.execute(uncertain,jpg().length,out->{throw new IOException("interrupted source");},at->{});
            throw new AssertionError("expected source interruption");
        } catch(IOException expected) {}

        var facade=new SiteCaptureOfflineCore(root,ZONE);
        var inspection=facade.inspectAndRecoverLocalOnly();
        must(inspection.verifiedFiles()==1&&inspection.preparedWithoutFetch()==1
                &&inspection.manualReview()==1&&inspection.remotelyUncertain()==1
                &&inspection.mode()==SiteCaptureOfflineCore.Mode.REVIEW_REQUIRED,
            "legacy archive must account for intact, prepared and interrupted entries");
        must(!Files.exists(archive.resolve(interrupted.relativePath()))
            &&Files.isRegularFile(archive.resolve(".quarantine").resolve(interrupted.opaqueId()+".part")),
            "legacy staged data must stay in place");

        var mixed=new MixedMediaRecoveryStore(archive,ZONE);
        var next=mixed.prepare(identity("mixed-after-legacy"),MixedMediaRecoveryStore.Kind.MP4,seen,0);
        must(next.relativePath().endsWith("/0005.mp4"),"all legacy states reserve daily numbers");
        mixed.execute(next,mp4().length,out->out.write(mp4()),at->{});
        var combined=facade.inspectAndRecoverLocalOnly();
        must(combined.verifiedFiles()==2&&combined.manualReview()==1
                &&combined.remotelyUncertain()==1&&combined.preparedWithoutFetch()==1,
            "preview must show both stores without losing reservations or pending states");

        byte[] damaged=jpg();
        damaged[3]^=1;
        Files.write(archive.resolve(intact.relativePath()),damaged);
        var damagedInspection=facade.inspectAndRecoverLocalOnly();
        must(damagedInspection.verifiedFiles()==1&&damagedInspection.manualReview()==2,
            "same-size, marker-valid damage must fail digest verification");
        Files.write(archive.resolve(intact.relativePath()),jpg());
        Path receipt=archive.resolve(".receipts").resolve(intact.opaqueId()+".receipt");
        Path pendingReceipt=receipt.resolveSibling(receipt.getFileName()+".next");
        Files.writeString(pendingReceipt,"interrupted metadata");
        var unfinished=facade.inspectAndRecoverLocalOnly();
        must(unfinished.manualReview()==2&&unfinished.verifiedFiles()==1
                &&Files.readString(pendingReceipt).equals("interrupted metadata"),
            "unfinished receipt must hold even a valid committed legacy file");
        Files.delete(pendingReceipt);
        Files.delete(receipt);
        Files.writeString(archive.resolve(".receipts").resolve(identity("orphan")+".receipt"),"prior claim");
        var missingReceipt=facade.inspectAndRecoverLocalOnly();
        must(missingReceipt.manualReview()==3&&missingReceipt.verifiedFiles()==1,
            "missing and orphaned legacy receipts must be surfaced");
        must(!Files.exists(receipt)&&!Files.exists(archive.resolve(prepared.relativePath())),
            "inspection must leave legacy metadata and media unchanged");
    }

}
