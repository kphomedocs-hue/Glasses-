package com.parkarsite.g6a;

import java.io.*;
import java.nio.file.*;
import java.time.ZoneId;
import java.util.*;

public final class FileArchive {
    public interface StreamWriter { void writeTo(OutputStream out) throws Exception; }
    public interface Validator { void validate(File part,long bytes) throws Exception; }

    private final File root;
    private final ZoneId zoneId;
    private final ImportLedger ledger;

    public FileArchive(File root,ZoneId zoneId,ImportLedger ledger){
        this.root=root; this.zoneId=zoneId; this.ledger=ledger;
    }

    public synchronized ImportRecord importOne(String opaqueId,MediaKind kind,long firstSeenEpochMs,
                                               StreamWriter writer,Validator validator) throws Exception {
        if(!OpaqueIdentity.isOpaqueId(opaqueId)) throw new IllegalArgumentException("opaqueId");
        ImportRecord existing=ledger.get(opaqueId);
        if(existing!=null) {
            if(existing.kind()!=kind) throw new IOException("Conflicting media kind");
            return existing;
        }

        String day=NumberingPolicy.dailyFolder(firstSeenEpochMs,zoneId);
        File dir=new File(root,day);
        if(Files.isSymbolicLink(dir.toPath())||(!dir.isDirectory()&&!dir.mkdirs())) throw new IOException("Cannot create day directory");

        String[] names=dir.list();
        if(names==null) throw new IOException("Cannot inspect day directory");
        List<String> existingNames=new ArrayList<>();
        for(String name:names) existingNames.add(name.endsWith(".part")?name.substring(0,name.length()-5):name);
        int next=NumberingPolicy.nextNumber(existingNames);
        String finalName=NumberingPolicy.fileName(next,kind);
        File finalFile=new File(dir,finalName);
        File part=new File(dir,finalName+".part");
        File source=new File(dir,"."+finalName+".source");

        for(File destination:List.of(finalFile,part,source)){
            if(!Files.notExists(destination.toPath(),LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Archive destination requires review");
        }
        // Claim before invoking a potentially single-use writer, even across a day change.
        // The claim survives a lost ledger. Only a validated ledger entry can bypass it.
        File claim=new File(root,".g6a-"+opaqueId+".claim");
        writeSynced(claim,day+"/"+finalName);
        Files.createFile(part.toPath());
        long bytes;
        try(FileOutputStream raw=new FileOutputStream(part);
            CountingOutputStream out=new CountingOutputStream(raw)){
            writer.writeTo(out);
            out.flush(); raw.getFD().sync(); bytes=out.count;
        }
        if(bytes<=0) throw new IOException("Empty import");
        validator.validate(part,bytes);
        writeSynced(source,opaqueId);
        moveCommitted(part,finalFile);

        long completed=System.currentTimeMillis();
        String rel=day+"/"+finalName;
        ImportRecord record=new ImportRecord(opaqueId,kind,rel,bytes,firstSeenEpochMs,completed,ImportRecord.COMMITTED);
        ledger.commit(record);
        return record;
    }

    private static void writeSynced(File file,String value) throws IOException {
        Files.createFile(file.toPath());
        try(FileOutputStream out=new FileOutputStream(file)){
            out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.write('\n');
            out.flush();
            out.getFD().sync();
        }
    }

    /** Retained for API compatibility. Partial data requires manual review. */
    public static int removeStaleParts(File root){ return 0; }

    private static void moveCommitted(File part,File finalFile) throws IOException {
        // ATOMIC_MOVE may replace an existing target on some providers.
        Files.move(part.toPath(),finalFile.toPath());
    }

    private static final class CountingOutputStream extends FilterOutputStream {
        long count;
        CountingOutputStream(OutputStream out){super(out);}
        @Override public void write(int b)throws IOException{out.write(b);count++;}
        @Override public void write(byte[] b,int off,int len)throws IOException{out.write(b,off,len);count+=len;}
    }
}
